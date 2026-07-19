package com.ecommerce.project.service.impl;

import com.ecommerce.project.dto.GameImageDTO;
import com.ecommerce.project.entity.GameImage;
import com.ecommerce.project.entity.Product;
import com.ecommerce.project.exception.APIException;
import com.ecommerce.project.exception.ResourceNotFoundException;
import com.ecommerce.project.repository.GameImageRepository;
import com.ecommerce.project.repository.ProductRepository;
import com.ecommerce.project.service.FileService;
import com.ecommerce.project.service.GameImageService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class GameImageServiceImp implements GameImageService {

    private static final int MAX_IMAGES_PER_PRODUCT = 10;

    private final GameImageRepository gameImageRepository;
    private final ProductRepository productRepository;
    private final FileService fileService;
    private final ModelMapper modelMapper;

    @Override
    @Transactional
    public GameImageDTO addImageToProduct(Long productId, MultipartFile file) throws IOException {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));

        int currentCount = gameImageRepository.countByProductProductId(productId);
        if (currentCount >= MAX_IMAGES_PER_PRODUCT) {
            throw new APIException(
                    "Cannot add image, this game has already had" + MAX_IMAGES_PER_PRODUCT + " image.");
        }

        String imageUrl = fileService.uploadImage(file);

        GameImage gameImage = new GameImage();
        gameImage.setImageUrl(imageUrl);
        gameImage.setDisplayOrder(currentCount); // gán thứ tự tiếp theo
        gameImage.setProduct(product);

        GameImage saved = gameImageRepository.save(gameImage);
        return modelMapper.map(saved, GameImageDTO.class);
    }

    @Override
    public List<GameImageDTO> getImagesByProduct(Long productId) {
        if (!productRepository.existsById(productId)) {
            throw new ResourceNotFoundException("Product", "productId", productId);
        }
        return gameImageRepository
                .findByProductProductIdOrderByDisplayOrder(productId)
                .stream()
                .map(img -> modelMapper.map(img, GameImageDTO.class))
                .toList();
    }

    @Override
    @Transactional
    public GameImageDTO deleteImage(Long productId, Long imageId) {
        // Kiểm tra game tồn tại
        if (!productRepository.existsById(productId)) {
            throw new ResourceNotFoundException("Product", "productId", productId);
        }
        // Kiểm tra ảnh thuộc đúng game này
        GameImage gameImage = gameImageRepository
                .findByImageIdAndProductProductId(imageId, productId)
                .orElseThrow(() -> new ResourceNotFoundException("GameImage", "imageId", imageId));

        gameImageRepository.delete(gameImage);

        // Reindex displayOrder sau khi xóa để không bị gap
        reindexDisplayOrder(productId);

        return modelMapper.map(gameImage, GameImageDTO.class);
    }

    @Override
    @Transactional
    public List<GameImageDTO> reorderImages(Long productId, List<Long> orderedImageIds) {
        if (!productRepository.existsById(productId)) {
            throw new ResourceNotFoundException("Product", "productId", productId);
        }

        List<GameImage> existingImages = gameImageRepository
                .findByProductProductIdOrderByDisplayOrder(productId);

        // Validate: list truyền vào phải khớp đúng số ảnh của game
        if (orderedImageIds.size() != existingImages.size()) {
            throw new APIException("List of image are not valid");
        }

        Map<Long, GameImage> imageMap = existingImages.stream()
                .collect(Collectors.toMap(GameImage::getImageId, Function.identity()));

        List<GameImage> reordered = new ArrayList<>();
        for (int i = 0; i < orderedImageIds.size(); i++) {
            Long id = orderedImageIds.get(i);
            GameImage img = imageMap.get(id);
            if (img == null) {
                throw new APIException("imageId " + id + " không thuộc game này.");
            }
            img.setDisplayOrder(i);
            reordered.add(img);
        }

        gameImageRepository.saveAll(reordered);

        return reordered.stream()
                .map(img -> modelMapper.map(img, GameImageDTO.class))
                .toList();
    }

    // Sau khi xóa, gán lại displayOrder 0, 1, 2, ... cho các ảnh còn lại
    private void reindexDisplayOrder(Long productId) {
        List<GameImage> remaining = gameImageRepository
                .findByProductProductIdOrderByDisplayOrder(productId);
        for (int i = 0; i < remaining.size(); i++) {
            remaining.get(i).setDisplayOrder(i);
        }
        gameImageRepository.saveAll(remaining);
    }
}
