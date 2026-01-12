package com.ecommerce.project.service;

import com.ecommerce.project.exceptions.APIException;
import com.ecommerce.project.exceptions.ResourceNotFoundException;
import com.ecommerce.project.model.Category;
import com.ecommerce.project.model.Product;
import com.ecommerce.project.payload.ProductDTO;
import com.ecommerce.project.payload.ProductResponse;
import com.ecommerce.project.repositories.CategoryRepository;
import com.ecommerce.project.repositories.ProductRepository;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.ProtectionDomain;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class ProductServiceImp implements ProductService {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    CategoryRepository  categoryRepository;

    @Autowired
    FileService fileService;

    @Autowired
    private ModelMapper modelMapper;

    @Value("${project.image}")
    String path;

    @Override
    public ProductDTO addProduct(Long categoryId, ProductDTO productDTO) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category",  "categoryId", categoryId));
        boolean isProductExist = true;
        List<Product> products = category.getProducts();
        for(Product product : products){
            if(product.getProductName().equals(productDTO.getProductName())){
                isProductExist = false;
                throw new APIException("Product already exists!");
            }
        }
        if(isProductExist){
            Product product = modelMapper.map(productDTO, Product.class);
            product.setCategory(category);
            product.setImage("default.png");
            double specialPrice = product.getPrice() - ((product.getDiscount() * 0.01) * product.getPrice());
            product.setSpecialPrice(specialPrice);
            productRepository.save(product);

            return modelMapper.map(product, ProductDTO.class);
        }
        return null;
    }

    @Override
    public ProductResponse getAllProducts() {
        List<Product> products = productRepository.findAll();
        if(products.isEmpty()) throw new APIException("No product found!");
        List<ProductDTO> productDTOList = products.stream()
                .map(product -> modelMapper.map(product, ProductDTO.class)).toList();
        ProductResponse productResponse = new ProductResponse();
        productResponse.setContent(productDTOList);
        return productResponse;
    }

    @Override
    public ProductResponse searchByCategoryId(Long categoryId) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category",  "categoryId", categoryId));
        List<Product> productsByCategory = productRepository.findByCategory(category);
        if(productsByCategory.isEmpty())
            throw new APIException("No product found!");
        List<ProductDTO> productDTOList = productsByCategory.stream()
                .map(product -> modelMapper.map(product, ProductDTO.class)).toList();
        ProductResponse productResponse = new ProductResponse();
        productResponse.setContent(productDTOList);
        return productResponse;
    }

    @Override
    public ProductResponse searchByKeyword(String keyword) {
        List<Product> productsByKeyword = productRepository.findByProductNameLikeIgnoreCase('%' + keyword + '%');
        if(productsByKeyword.isEmpty())
            throw new APIException("No product found!");
        List<ProductDTO> productDTOList = productsByKeyword.stream()
                .map(product -> modelMapper.map(product, ProductDTO.class)).toList();
        ProductResponse productResponse = new ProductResponse();
        productResponse.setContent(productDTOList);
        return productResponse;
    }

    @Override
    public ProductDTO updateProductById(Long productId, ProductDTO productDTO) {
        Product productWithId = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product",  "productId", productId));

        productWithId.setProductName(productDTO.getProductName());
        productWithId.setDescription(productDTO.getDescription());
        productWithId.setPrice(productDTO.getPrice());
        productWithId.setDiscount(productDTO.getDiscount());
        double specialPrice = productWithId.getPrice() - ((productWithId.getDiscount() * 0.01) * productWithId.getPrice());
        productWithId.setSpecialPrice(specialPrice);

        productRepository.save(productWithId);
        return modelMapper.map(productWithId, ProductDTO.class);
    }

    @Override
    public ProductDTO deleteProductById(Long productId) {
        Product deletedProduct = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product",  "productId", productId));
        productRepository.delete(deletedProduct);
        return modelMapper.map(deletedProduct, ProductDTO.class);
    }

    @Override
    public ProductDTO updateProductImage(Long productId, MultipartFile file) throws IOException {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product",  "productId", productId));

        String fileName = fileService.uploadImage(path, file);
        product.setImage(fileName);
        productRepository.save(product);
        return modelMapper.map(product, ProductDTO.class);
    }
}

