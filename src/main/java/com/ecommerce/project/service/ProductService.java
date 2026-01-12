package com.ecommerce.project.service;

import com.ecommerce.project.payload.ProductDTO;
import com.ecommerce.project.payload.ProductResponse;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface ProductService {
    public ProductDTO addProduct(Long categoryId, ProductDTO productDTO);
    public ProductResponse getAllProducts();
    public ProductResponse searchByCategoryId(Long categoryId);
    public ProductResponse searchByKeyword(String keyword);
    public ProductDTO updateProductById(Long productId, ProductDTO productDTO);
    public ProductDTO deleteProductById(Long productId);
    public ProductDTO updateProductImage(Long productId, MultipartFile file) throws IOException;
}
