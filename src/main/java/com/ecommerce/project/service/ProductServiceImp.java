package com.ecommerce.project.service;

import com.ecommerce.project.exceptions.APIException;
import com.ecommerce.project.exceptions.ResourceNotFoundException;
import com.ecommerce.project.model.Cart;
import com.ecommerce.project.model.Category;
import com.ecommerce.project.model.Product;
import com.ecommerce.project.payload.ProductDTO;
import com.ecommerce.project.payload.ProductResponse;
import com.ecommerce.project.repositories.CartItemRepository;
import com.ecommerce.project.repositories.CartRepository;
import com.ecommerce.project.repositories.CategoryRepository;
import com.ecommerce.project.repositories.ProductRepository;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

@Service
public class ProductServiceImp implements ProductService {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    CategoryRepository  categoryRepository;

    @Autowired
    FileService fileService;

    @Autowired
    private CartItemRepository cartItemRepository;

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private CartService cartService;

    @Autowired
    private ModelMapper modelMapper;

    @Value("${project.image}")
    private String path;

    @Value("${project.image.baseurl}")
    private String imageBaseURL;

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
    public ProductResponse getAllProducts(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder, String category, String keyword) {
        Sort sortInfo = sortOrder.equalsIgnoreCase("asc")
                        ? Sort.by(sortBy).ascending()
                        : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(pageNumber, pageSize, sortInfo);
        Specification<Product> specification = Specification.where(null);
        if(keyword != null && !keyword.isEmpty()){
            specification = specification.and(((root, query, criteriaBuilder) ->
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("productName")), "%" + keyword.toLowerCase() + "%")
                    ));
        }

        if(category != null && !category.isEmpty()){
            specification = specification.and(((root, query, criteriaBuilder) ->
                        criteriaBuilder.like(root.get("category").get("categoryName"), category)
                    ));
        }
        Page<Product> productPage = productRepository.findAll(specification, pageable);

        if(productPage.isEmpty()) throw new APIException("No product found!");

        List<ProductDTO> productDTOList = productPage.stream()
                .map(product -> {
                    ProductDTO productDTO = modelMapper.map(product, ProductDTO.class);
                    return productDTO;
                }).toList();
        ProductResponse productResponse = new ProductResponse();

        productResponse.setContent(productDTOList);
        productResponse.setTotalPages(productPage.getTotalPages());
        productResponse.setTotalElements(productPage.getTotalElements());
        productResponse.setPageNumber(productPage.getNumber());
        productResponse.setPageSize(productPage.getSize());
        productResponse.setLastPage(productPage.isLast());

            return productResponse;
    }


    @Override
    public ProductDTO getProduct(Long productId) {
        Optional<Product> product = productRepository.findById(productId);
        ProductDTO productDTO = modelMapper.map(product, ProductDTO.class);
        return productDTO;
    }

    public String constructImage(String imageName) {
        return imageBaseURL.endsWith("/") ? imageBaseURL + imageName : imageBaseURL + "/" + imageName;
    }

    @Override
    public ProductResponse searchByCategoryId(Long categoryId, Integer pageNumber, Integer pageSize, String sortBy, String sortOrder) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category",  "categoryId", categoryId));

        Sort sortInfo = sortOrder.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(pageNumber, pageSize, sortInfo);

        Page<Product> productPage = productRepository.findByCategory(category, pageable);
        if(productPage.isEmpty()) throw new APIException("No product found!");

        List<ProductDTO> productDTOList = productPage.stream()
                .map(product -> modelMapper.map(product, ProductDTO.class)).toList();
        ProductResponse productResponse = new ProductResponse();

        productResponse.setContent(productDTOList);
        productResponse.setTotalPages(productPage.getTotalPages());
        productResponse.setTotalElements(productPage.getTotalElements());
        productResponse.setPageNumber(productPage.getNumber());
        productResponse.setPageSize(productPage.getSize());
        productResponse.setLastPage(productPage.isLast());

        return productResponse;
    }

    @Override
    public ProductResponse searchByKeyword(String keyword, Integer pageNumber, Integer pageSize, String sortBy, String sortOrder) {
        Sort sortInfo = sortOrder.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(pageNumber, pageSize, sortInfo);
        Page<Product> productPage = productRepository
                .findByProductNameLikeIgnoreCase('%' + keyword + '%', pageable);

        if(productPage.isEmpty())
            throw new APIException("No product found!");

        List<ProductDTO> productDTOList = productPage.stream()
                .map(product -> modelMapper.map(product, ProductDTO.class)).toList();
        ProductResponse productResponse = new ProductResponse();

        productResponse.setContent(productDTOList);
        productResponse.setTotalPages(productPage.getTotalPages());
        productResponse.setTotalElements(productPage.getTotalElements());
        productResponse.setPageNumber(productPage.getNumber());
        productResponse.setPageSize(productPage.getSize());
        productResponse.setLastPage(productPage.isLast());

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

        List<Cart> carts = cartRepository.findCartsByProductId(productId);
        carts.forEach(cart -> {
            cartService.updateProductInCart(cart.getCartId(), productId);
        });

        return modelMapper.map(productWithId, ProductDTO.class);
    }

    @Override
    public ProductDTO deleteProductById(Long productId) {
        Product deletedProduct = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product",  "productId", productId));
        productRepository.delete(deletedProduct);

        List<Cart> carts = cartRepository.findCartsByProductId(productId);

        carts.forEach(cart -> {
            cartService.deleteProduct(cart.getCartId(),  productId);
        });

        return modelMapper.map(deletedProduct, ProductDTO.class);
    }

    @Override
    public ProductDTO updateProductImage(Long productId, MultipartFile file) throws IOException {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product",  "productId", productId));
        String imageURL = fileService.uploadImage(file);
        product.setImage(imageURL);
        productRepository.save(product);
        return modelMapper.map(product, ProductDTO.class);
    }
}

