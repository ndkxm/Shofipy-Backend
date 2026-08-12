package com.ecommerce.project.controller;

import com.ecommerce.project.dto.BulkDeleteRequest;
import com.ecommerce.project.dto.GameKeyResponse;
import com.ecommerce.project.service.GameKeyService;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin")
public class GameKeyController {

    private final GameKeyService gameKeyService;

    /**
     * GET /api/admin/products/{productId}/keys?pageNumber=0&pageSize=20
     * Returns paginated key list + summary stats for a product.
     */
    @GetMapping("/products/{productId}/keys")
    @Operation(description = "Get paginated game keys for a product")
    public ResponseEntity<GameKeyResponse> getKeys(
            @PathVariable Long productId,
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "20") int pageSize) {

        return ResponseEntity.ok(gameKeyService.getKeysByProduct(productId, pageNumber, pageSize));
    }

    /**
     * POST /api/admin/products/{productId}/keys
     * Body: { "keyCodes": ["KEY1", "KEY2", ...] }
     * Adds keys from a plain list; duplicates are silently skipped.
     */
    @PostMapping("/products/{productId}/keys")
    @Operation(description = "Add game keys manually (JSON list)")
    public ResponseEntity<GameKeyResponse> addKeys(
            @PathVariable Long productId,
            @RequestBody Map<String, List<String>> body) {

        List<String> keyCodes = body.getOrDefault("keyCodes", List.of());
        GameKeyResponse response = gameKeyService.addKeys(productId, keyCodes);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * POST /api/admin/products/{productId}/keys/csv (multipart)
     * Accepts a CSV file (header optional, one or many keys per line,
     * comma-separated).
     * Large files are batch-processed in chunks of 500 rows to keep memory bounded.
     */
    @PostMapping(value = "/products/{productId}/keys/csv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(description = "Add game keys from CSV upload (batch-processed)")
    public ResponseEntity<GameKeyResponse> addKeysFromCsv(
            @PathVariable Long productId,
            @RequestParam("file") MultipartFile file) throws IOException {

        GameKeyResponse response = gameKeyService.addKeysFromCsv(productId, file);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * DELETE /api/admin/game-keys
     * Body: { "keyIds": [1, 2, 3] }
     * Deletes selected AVAILABLE keys. SOLD / RESERVED keys in the list are
     * silently skipped.
     */
    @DeleteMapping("/game-keys")
    @Operation(description = "Bulk-delete game keys (AVAILABLE only)")
    public ResponseEntity<Map<String, Object>> deleteKeys(
            @RequestBody @Valid BulkDeleteRequest request) {

        int deleted = gameKeyService.deleteKeys(request.getKeyIds());
        return ResponseEntity.ok(Map.of(
                "deleted", deleted,
                "message", deleted + " key(s) deleted successfully."));
    }
}
