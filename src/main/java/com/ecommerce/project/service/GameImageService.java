package com.ecommerce.project.service;

import com.ecommerce.project.dto.GameImageDTO;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

public interface GameImageService {

    /**
     * Upload và thêm một ảnh mô tả vào game.
     * Ảnh sẽ được đẩy lên Cloudinary và lưu record vào bảng game_images.
     */
    GameImageDTO addImageToProduct(Long productId, MultipartFile file) throws IOException;

    /**
     * Lấy toàn bộ ảnh mô tả của một game, sắp xếp theo displayOrder tăng dần.
     */
    List<GameImageDTO> getImagesByProduct(Long productId);

    /**
     * Xóa một ảnh mô tả cụ thể theo imageId.
     * Kiểm tra ảnh có thuộc đúng productId không để tránh xóa nhầm.
     */
    GameImageDTO deleteImage(Long productId, Long imageId);

    /**
     * Cập nhật thứ tự hiển thị của danh sách ảnh.
     * Nhận vào list imageId theo đúng thứ tự mong muốn.
     */
    List<GameImageDTO> reorderImages(Long productId, List<Long> orderedImageIds);
}
