package com.ecommerce.project.controller;

import com.ecommerce.project.payload.ProductDTO;
import com.ecommerce.project.payload.ProductResponse;
import com.ecommerce.project.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

import static com.ecommerce.project.config.AppConstant.*;
import static com.ecommerce.project.config.AppConstant.SORT_ORDER;

@RestController
@RequestMapping("/api")
public class ProductController {

    private ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping("/public/products")
    @Operation(description = "Get All Products")
    public ResponseEntity<ProductResponse> getAllProducts(
            @RequestParam(name = "pageNumber", defaultValue = PAGE_NUMBER, required = false) Integer pageNumber,
            @RequestParam(name = "pageSize", defaultValue = PAGE_SIZE, required = false) Integer pageSize,
            @RequestParam(name = "sortBy", defaultValue = SORT_PRODUCTS_BY) String sortBy,
            @RequestParam(name = "sortOrder", defaultValue = SORT_ORDER) String sortOrder,
            @RequestParam(name = "category", required = false) String category,
            @RequestParam(name = "keyword", required = false) String keyword
    ) {
        ProductResponse productResponse = productService.getAllProducts(pageNumber, pageSize, sortBy, sortOrder, category, keyword);
        return new ResponseEntity<>(productResponse, HttpStatus.OK);
    }


    @GetMapping("/public/products/{productId}")
    @Operation(description = "Get product with ID")
    public ResponseEntity<ProductDTO> getProduct(@PathVariable Long productId) {
        ProductDTO product = productService.getProduct(productId);
        return new ResponseEntity<ProductDTO>(product, HttpStatus.OK);
    }


    @GetMapping("/public/categories/{categoryId}/products")
    @Operation(description = "Get All Product By CategoryID")
    public ResponseEntity<ProductResponse> getAllProductsByCategoryId(
            @PathVariable Long categoryId,
            @RequestParam(name = "pageNumber", defaultValue = PAGE_NUMBER, required = false) Integer pageNumber,
            @RequestParam(name = "pageSize", defaultValue = PAGE_SIZE, required = false) Integer pageSize,
            @RequestParam(name = "sortBy", defaultValue = SORT_PRODUCTS_BY) String sortBy,
            @RequestParam(name = "sortOrder", defaultValue = SORT_ORDER) String sortOrder
    ) {
        ProductResponse productResponse = productService
                .searchByCategoryId(categoryId,  pageNumber, pageSize, sortBy, sortOrder);
        return new ResponseEntity<>(productResponse, HttpStatus.OK);
    }

    @GetMapping("/public/products/keyword/{keyword}")
    @Operation(description = "Get All Product By Keyword")
    public ResponseEntity<ProductResponse> getAllProductsByKeyword(
            @PathVariable String keyword,
            @RequestParam(name = "pageNumber", defaultValue = PAGE_NUMBER, required = false) Integer pageNumber,
            @RequestParam(name = "pageSize", defaultValue = PAGE_SIZE, required = false) Integer pageSize,
            @RequestParam(name = "sortBy", defaultValue = SORT_PRODUCTS_BY) String sortBy,
            @RequestParam(name = "sortOrder", defaultValue = SORT_ORDER) String sortOrder
    ) {
        ProductResponse productResponse = productService
                .searchByKeyword(keyword,   pageNumber, pageSize, sortBy, sortOrder);
        return new ResponseEntity<>(productResponse, HttpStatus.OK);
    }

    @PostMapping("/admin/categories/{categoryId}/product")
    @Operation(description = "Add Product")
    public ResponseEntity<ProductDTO> addProduct(@PathVariable Long categoryId,
                                                 @RequestBody @Valid ProductDTO productDTO) {
        ProductDTO status =  productService.addProduct(categoryId, productDTO);
        return new ResponseEntity<>(status,HttpStatus.CREATED);
    }

    @PutMapping("/admin/products/{productId}")
    @Operation(description = "Update Product")
    public ResponseEntity<ProductDTO>  updateProduct(@PathVariable Long productId,
                                                     @RequestBody ProductDTO productDTO) {
        ProductDTO updatedProduct = productService.updateProductById(productId, productDTO);
        return new ResponseEntity<>(updatedProduct, HttpStatus.OK);
    }

    @DeleteMapping("/admin/products/{productId}")
    @Operation(description = "Delete Product")
    public ResponseEntity<ProductDTO> deleteProduct(@PathVariable Long productId) {
        ProductDTO status = productService.deleteProductById(productId);
        return new ResponseEntity<>(status, HttpStatus.OK);
    }

    @PutMapping(value = "/products/{productId}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(description = "Update Product Image")
    public ResponseEntity<ProductDTO> updateProductImage(@PathVariable Long productId,
                                                         @RequestParam("file") MultipartFile file) throws IOException {
        ProductDTO updatedProductImage = productService.updateProductImage(productId, file);
        return new ResponseEntity<ProductDTO>(updatedProductImage, HttpStatus.OK);
    }
}
