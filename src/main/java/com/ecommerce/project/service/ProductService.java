package com.ecommerce.project.service;

import com.ecommerce.project.payload.ProductDTO;
import com.ecommerce.project.payload.ProductResponse;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface ProductService {
    public ProductDTO addProduct(Long categoryId, ProductDTO productDTO);
    public ProductResponse getAllProducts(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder, String category, String keyword);
    public ProductResponse searchByCategoryId(Long categoryId, Integer pageNumber, Integer pageSize, String sortBy, String sortOrder);
    public ProductResponse searchByKeyword(String keyword, Integer pageNumber, Integer pageSize, String sortBy, String sortOrder);
    public ProductDTO updateProductById(Long productId, ProductDTO productDTO);
    public ProductDTO getProduct(Long productId);
    public ProductDTO deleteProductById(Long productId);
    public ProductDTO updateProductImage(Long productId, MultipartFile file) throws IOException;
}
