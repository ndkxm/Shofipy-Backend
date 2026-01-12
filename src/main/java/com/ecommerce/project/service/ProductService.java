package com.ecommerce.project.service;

import com.ecommerce.project.payload.ProductDTO;
import com.ecommerce.project.payload.ProductResponse;

public interface ProductService {
    public ProductDTO addProduct(Long categoryId, ProductDTO productDTO);
    public ProductResponse getAllProducts();
    public ProductResponse searchByCategoryId(Long categoryId);
    public ProductResponse searchByKeyword(String keyword);
    public ProductDTO updateProduct(Long productId, ProductDTO productDTO);
}
