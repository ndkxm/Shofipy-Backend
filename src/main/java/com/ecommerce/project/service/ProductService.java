package com.ecommerce.project.service;

import com.ecommerce.project.dto.ProductDTO;
import com.ecommerce.project.dto.ProductResponse;
import com.ecommerce.project.dto.TopProductResponse;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

public interface ProductService {
    ProductDTO addProduct(ProductDTO productDTO);
    ProductDTO addProductWithMedia(ProductDTO productDTO, MultipartFile thumbnail, List<MultipartFile> descriptionImages) throws IOException;
    ProductResponse getAllProducts(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder, String category, String keyword, String genre);
    ProductResponse searchByCategoryId(Long categoryId, Integer pageNumber, Integer pageSize, String sortBy, String sortOrder);
    ProductResponse searchByKeyword(String keyword, Integer pageNumber, Integer pageSize, String sortBy, String sortOrder);
    ProductDTO updateProductById(Long productId, ProductDTO productDTO);
    ProductDTO getProduct(Long productId);
    ProductDTO deleteProductById(Long productId);
    ProductDTO updateProductImage(Long productId, MultipartFile file) throws IOException;
    List<TopProductResponse> getTopProduct(int limit);
}
