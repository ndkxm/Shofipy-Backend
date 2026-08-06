package com.ecommerce.project.controller;

import com.ecommerce.project.dto.GameImageDTO;
import com.ecommerce.project.service.GameImageService;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class GameImageController {

    private final GameImageService gameImageService;

    @GetMapping("/public/products/{productId}/images")
    @Operation(description = "Get all description images of a game")
    public ResponseEntity<List<GameImageDTO>> getGameImages(@PathVariable Long productId) {
        List<GameImageDTO> images = gameImageService.getImagesByProduct(productId);
        return new ResponseEntity<>(images, HttpStatus.OK);
    }

    @PostMapping(value = "/admin/products/{productId}/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(description = "Upload and add a description image to a game (Admin only)")
    public ResponseEntity<GameImageDTO> addGameImage(
            @PathVariable Long productId,
            @RequestParam("file") MultipartFile file) throws IOException {
        GameImageDTO savedImage = gameImageService.addImageToProduct(productId, file);
        return new ResponseEntity<>(savedImage, HttpStatus.CREATED);
    }

    @DeleteMapping("/admin/products/{productId}/images/{imageId}")
    @Operation(description = "Delete a specific description image from a game (Admin only)")
    public ResponseEntity<GameImageDTO> deleteGameImage(
            @PathVariable Long productId,
            @PathVariable Long imageId) {
        GameImageDTO deletedImage = gameImageService.deleteImage(productId, imageId);
        return new ResponseEntity<>(deletedImage, HttpStatus.OK);
    }

    @PatchMapping("/admin/products/{productId}/images/reorder")
    @Operation(description = "Reorder description images of a game (Admin only)")
    public ResponseEntity<List<GameImageDTO>> reorderGameImages(
            @PathVariable Long productId,
            @RequestBody List<Long> orderedImageIds) {
        List<GameImageDTO> reorderedImages = gameImageService.reorderImages(productId, orderedImageIds);
        return new ResponseEntity<>(reorderedImages, HttpStatus.OK);
    }
}
