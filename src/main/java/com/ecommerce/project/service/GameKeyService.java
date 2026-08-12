package com.ecommerce.project.service;

import com.ecommerce.project.dto.GameKeyDTO;
import com.ecommerce.project.dto.GameKeyResponse;
import com.ecommerce.project.entity.GameKey;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

public interface GameKeyService {

    /** Claim one AVAILABLE key at checkout time — called by order service */
    GameKey getAvailableGameKey(Long productId);

    /** Add keys from a plain list of key-code strings (admin — manual entry) */
    GameKeyResponse addKeys(Long productId, List<String> keyCodes);

    /**
     * Add keys from a CSV file (admin — upload).
     * Supports both header-less CSVs (one key per line) and
     * files with a header row (first line skipped if it is not a valid key).
     * Large files are processed in configurable batches to bound memory usage.
     */
    GameKeyResponse addKeysFromCsv(Long productId, MultipartFile file) throws IOException;

    /** Paginated list of all keys for a given product */
    GameKeyResponse getKeysByProduct(Long productId, int pageNumber, int pageSize);

    /**
     * Bulk-delete keys. Only AVAILABLE keys are deleted;
     * SOLD / RESERVED keys are silently skipped to protect order integrity.
     * Returns the number of keys actually deleted.
     */
    int deleteKeys(List<Long> keyIds);
}
