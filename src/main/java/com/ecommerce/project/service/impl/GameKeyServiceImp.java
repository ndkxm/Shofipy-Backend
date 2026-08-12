package com.ecommerce.project.service.impl;

import com.ecommerce.project.dto.GameKeyDTO;
import com.ecommerce.project.dto.GameKeyResponse;
import com.ecommerce.project.entity.GameKey;
import com.ecommerce.project.entity.GameKeyStatus;
import com.ecommerce.project.entity.Product;
import com.ecommerce.project.exception.ResourceNotFoundException;
import com.ecommerce.project.repository.GameKeyRepository;
import com.ecommerce.project.repository.ProductRepository;
import com.ecommerce.project.service.GameKeyService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class GameKeyServiceImp implements GameKeyService {

    /** How many GameKey entities to flush to the DB per batch when processing CSV */
    private static final int BATCH_SIZE = 500;

    private final GameKeyRepository gameKeyRepository;
    private final ProductRepository productRepository;

    // ─────────────────────────── Order-time ────────────────────────────────

    @Override
    @Transactional
    public GameKey getAvailableGameKey(Long productId) {
        GameKey gameKey = gameKeyRepository.findFirstByStatusdAndProductId(
                GameKeyStatus.AVAILABLE.name(), productId);
        if (gameKey == null) {
            throw new ResourceNotFoundException("Game Key");
        }
        return gameKey;
    }

    // ─────────────────────────── Admin: add keys ───────────────────────────

    @Override
    @Transactional
    public GameKeyResponse addKeys(Long productId, List<String> keyCodes) {
        // Use pessimistic write lock so concurrent order payments cannot
        // interleave their quantity update with ours.
        Product product = findProductForUpdate(productId);
        List<GameKeyDTO> added = new ArrayList<>();

        for (String raw : keyCodes) {
            String code = raw.strip();
            if (code.isEmpty()) continue;
            if (gameKeyRepository.existsByKeyCode(code)) {
                log.debug("Skipping duplicate key: {}", code);
                continue;
            }
            GameKey key = new GameKey();
            key.setKeyCode(code);
            key.setStatus(GameKeyStatus.AVAILABLE);
            key.setProduct(product);
            GameKey saved = gameKeyRepository.save(key);
            added.add(toDTO(saved));
        }

        // Sync product quantity with newly added AVAILABLE keys
        if (!added.isEmpty()) {
            product.setQuantity((product.getQuantity() == null ? 0L : product.getQuantity()) + added.size());
            productRepository.save(product);
        }

        log.info("Added {} keys for product {}", added.size(), productId);
        return buildResponse(productId, added);
    }

    @Override
    @Transactional
    public GameKeyResponse addKeysFromCsv(Long productId, MultipartFile file) throws IOException {
        // Lock the product row up-front for the entire CSV import transaction.
        Product product = findProductForUpdate(productId);
        List<GameKeyDTO> added = new ArrayList<>();
        List<GameKey> batch = new ArrayList<>(BATCH_SIZE);
        boolean firstLine = true;

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {

            String line;
            while ((line = reader.readLine()) != null) {
                String raw = line.strip();
                if (raw.isEmpty()) continue;

                // Detect and skip a header row:
                // A header is considered any first line that contains letters
                // but no digits (typical header like "key_code", "code", etc.)
                if (firstLine) {
                    firstLine = false;
                    if (looksLikeHeader(raw)) {
                        log.debug("Skipping CSV header: {}", raw);
                        continue;
                    }
                }

                // A CSV line may have multiple comma-separated keys
                for (String segment : raw.split(",")) {
                    String code = segment.strip();
                    if (code.isEmpty()) continue;
                    if (gameKeyRepository.existsByKeyCode(code)) {
                        log.debug("Skipping duplicate key: {}", code);
                        continue;
                    }
                    GameKey key = new GameKey();
                    key.setKeyCode(code);
                    key.setStatus(GameKeyStatus.AVAILABLE);
                    key.setProduct(product);
                    batch.add(key);

                    // Flush batch to DB to avoid holding everything in memory
                    if (batch.size() >= BATCH_SIZE) {
                        List<GameKey> saved = gameKeyRepository.saveAll(batch);
                        saved.forEach(k -> added.add(toDTO(k)));
                        batch.clear();
                        log.debug("Flushed batch of {} keys for product {}", BATCH_SIZE, productId);
                    }
                }
            }
        }

        // Flush remaining
        if (!batch.isEmpty()) {
            List<GameKey> saved = gameKeyRepository.saveAll(batch);
            saved.forEach(k -> added.add(toDTO(k)));
        }

        // Sync product quantity with newly added AVAILABLE keys
        if (!added.isEmpty()) {
            product.setQuantity((product.getQuantity() == null ? 0L : product.getQuantity()) + added.size());
            productRepository.save(product);
        }

        log.info("CSV import: added {} keys for product {}", added.size(), productId);
        return buildResponse(productId, added);
    }

    // ─────────────────────────── Admin: list keys ──────────────────────────

    @Override
    @Transactional(readOnly = true)
    public GameKeyResponse getKeysByProduct(Long productId, int pageNumber, int pageSize) {
        findProduct(productId); // existence check
        Page<GameKey> page = gameKeyRepository.findByProductProductIdOrderByGameKeyIdDesc(
                productId, PageRequest.of(pageNumber, pageSize));

        List<GameKeyDTO> content = page.getContent().stream().map(this::toDTO).toList();

        long total     = gameKeyRepository.countByProductProductId(productId);
        long available = gameKeyRepository.countByProductProductIdAndStatus(productId, GameKeyStatus.AVAILABLE);
        long sold      = gameKeyRepository.countByProductProductIdAndStatus(productId, GameKeyStatus.SOLD);
        long reserved  = gameKeyRepository.countByProductProductIdAndStatus(productId, GameKeyStatus.RESERVED);

        return GameKeyResponse.builder()
                .content(content)
                .pageNumber(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .lastPage(page.isLast())
                .totalKeys(total)
                .availableKeys(available)
                .soldKeys(sold)
                .reservedKeys(reserved)
                .build();
    }

    // ─────────────────────────── Admin: delete keys ────────────────────────

    @Override
    @Transactional
    public int deleteKeys(List<Long> keyIds) {
        // Only AVAILABLE keys may be deleted — SOLD/RESERVED are skipped silently
        List<GameKey> deletable = gameKeyRepository.findByGameKeyIdInAndStatus(
                keyIds, GameKeyStatus.AVAILABLE);
        if (deletable.isEmpty()) return 0;

        // Group by product so we can update each product's quantity
        deletable.stream()
                .filter(k -> k.getProduct() != null)
                .collect(java.util.stream.Collectors.groupingBy(
                        k -> k.getProduct().getProductId()))
                .forEach((prodId, keys) -> {
                    // Pessimistic lock per product to prevent lost-update with orders
                    Product product = findProductForUpdate(prodId);
                    long newQty = Math.max(0L,
                            (product.getQuantity() == null ? 0L : product.getQuantity()) - keys.size());
                    product.setQuantity(newQty);
                    productRepository.save(product);
                });

        gameKeyRepository.deleteAll(deletable);
        log.info("Deleted {} AVAILABLE keys", deletable.size());
        return deletable.size();
    }

    // ─────────────────────────── Helpers ───────────────────────────────────

    /** Existence check only — no lock needed for read-only operations. */
    private Product findProduct(Long productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));
    }

    /**
     * Fetches the product with a PESSIMISTIC_WRITE lock (SELECT … FOR UPDATE).
     * Use whenever the caller is about to mutate product.quantity so that
     * concurrent order transactions cannot produce a lost-update.
     */
    private Product findProductForUpdate(Long productId) {
        return productRepository.findByProductIdForUpdate(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));
    }

    private GameKeyDTO toDTO(GameKey key) {
        return GameKeyDTO.builder()
                .gameKeyId(key.getGameKeyId())
                .keyCode(key.getKeyCode())
                .status(key.getStatus())
                .productId(key.getProduct() != null ? key.getProduct().getProductId() : null)
                .build();
    }

    /**
     * Heuristic: a line is treated as a CSV header if it contains only
     * alphabetic, underscore, hyphen, or space characters (no digits).
     * Examples that would be detected: "key_code", "Key Code", "code"
     * Examples that would NOT be detected: "XXXX-1234-ABCD"
     */
    private boolean looksLikeHeader(String line) {
        return line.matches("[A-Za-z_ ,\\-]+");
    }

    private GameKeyResponse buildResponse(Long productId, List<GameKeyDTO> added) {
        long total     = gameKeyRepository.countByProductProductId(productId);
        long available = gameKeyRepository.countByProductProductIdAndStatus(productId, GameKeyStatus.AVAILABLE);
        long sold      = gameKeyRepository.countByProductProductIdAndStatus(productId, GameKeyStatus.SOLD);
        long reserved  = gameKeyRepository.countByProductProductIdAndStatus(productId, GameKeyStatus.RESERVED);

        return GameKeyResponse.builder()
                .content(added)
                .pageNumber(0)
                .pageSize(added.size())
                .totalElements(added.size())
                .totalPages(1)
                .lastPage(true)
                .totalKeys(total)
                .availableKeys(available)
                .soldKeys(sold)
                .reservedKeys(reserved)
                .build();
    }
}
