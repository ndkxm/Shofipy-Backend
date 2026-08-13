package com.ecommerce.project.service.impl;

import com.ecommerce.project.controller.ProductController;
import com.ecommerce.project.exception.APIException;
import com.ecommerce.project.exception.ResourceNotFoundException;
import com.ecommerce.project.entity.Cart;
import com.ecommerce.project.entity.Category;
import com.ecommerce.project.entity.Developer;
import com.ecommerce.project.entity.GameImage;
import com.ecommerce.project.entity.Genre;
import com.ecommerce.project.entity.Product;
import com.ecommerce.project.entity.Publisher;
import com.ecommerce.project.dto.ProductDTO;
import com.ecommerce.project.dto.ProductResponse;
import com.ecommerce.project.dto.TopProductResponse;
import com.ecommerce.project.dto.projection.TopProductProjection;
import com.ecommerce.project.repository.CartItemRepository;
import com.ecommerce.project.repository.CartRepository;
import com.ecommerce.project.repository.CategoryRepository;
import com.ecommerce.project.repository.DeveloperRepository;
import com.ecommerce.project.repository.GameImageRepository;
import com.ecommerce.project.repository.GenreRepository;
import com.ecommerce.project.repository.ProductRepository;
import com.ecommerce.project.repository.PublisherRepository;
import com.ecommerce.project.service.CartService;
import com.ecommerce.project.service.FileService;
import com.ecommerce.project.service.ProductService;

import jakarta.persistence.criteria.Join;
import lombok.RequiredArgsConstructor;

import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ProductServiceImp implements ProductService {

    private final GameImageRepository gameImageRepository;

    private final ProductRepository productRepository;

    private final CategoryRepository categoryRepository;

    private final DeveloperRepository developerRepository;

    private final GenreRepository genreRepository;

    private final PublisherRepository publisherRepository;

    private final FileService fileService;

    private final CartRepository cartRepository;

    private final CartService cartService;

    private final ModelMapper modelMapper;

    @Value("${project.image}")
    private String path;

    @Value("${project.image.baseurl}")
    private String imageBaseURL;

    @Override
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    public ProductDTO addProduct(ProductDTO productDTO) {
        Set<Long> categoriesId = productDTO.getCategoriesId();
        Set<Long> genresId = productDTO.getGenresId();
        Set<Long> developersId = productDTO.getDevelopersId();
        Long publisherId = productDTO.getPublisherId();
        Set<Category> categories = new HashSet<>(
                categoryRepository.findAllById(productDTO.getCategoriesId()));
        if (categories.size() != categoriesId.size()) {
            throw new APIException("One or more category IDs are invalid.");
        }

        Set<Genre> genres = new HashSet<>(
                genreRepository.findAllById(genresId));
        if (genres.size() != genresId.size()) {
            throw new APIException("One or more genre IDs are invalid.");
        }

        Set<Developer> developers = new HashSet<>(
                developerRepository.findAllById(developersId));
        if (developers.size() != developersId.size()) {
            throw new APIException("One or more developer IDs are invalid.");
        }

        Publisher publisher = publisherRepository.findById(publisherId)
                .orElseThrow(() -> new APIException("No publisher found!"));

        boolean isProductExist = true;
        List<Product> products = productRepository.findByProductName(productDTO.getProductName());
        if (!products.isEmpty()) {
            isProductExist = false;
            throw new APIException("Product already exists!");
        }
        if (isProductExist) {
            Product product = modelMapper.map(productDTO, Product.class);
            product.setCategories(categories);
            product.setDevelopers(developers);
            product.setPublisher(publisher);
            product.setGenres(genres);
            product.setThumbnail("default.png");
            product.setDescription(productDTO.getDescription());
            product.setDiscount(productDTO.getDiscount());
            product.setReservedQuantity(0L);
            product.setWindows(productDTO.isWindows());
            product.setLinux(productDTO.isLinux());
            product.setMac(productDTO.isMac());
            BigDecimal specialPrice = calculateSpecialPrice(product.getPrice(), product.getDiscount());
            product.setSpecialPrice(specialPrice);
            productRepository.save(product);
            return modelMapper.map(product, ProductDTO.class);
        }
        return null;
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public ProductDTO addProductWithMedia(ProductDTO productDTO,
            MultipartFile thumbnail,
            List<MultipartFile> descriptionImages) throws IOException {
        // 1. Validate & resolve relations
        Set<Long> categoriesId = productDTO.getCategoriesId();
        Set<Long> genresId = productDTO.getGenresId();
        Set<Long> developersId = productDTO.getDevelopersId();
        Long publisherId = productDTO.getPublisherId();

        Set<Category> categories = new HashSet<>(categoryRepository.findAllById(categoriesId));
        if (categories.size() != categoriesId.size())
            throw new APIException("One or more category IDs are invalid.");

        Set<Genre> genres = new HashSet<>(genreRepository.findAllById(genresId));
        if (genres.size() != genresId.size())
            throw new APIException("One or more genre IDs are invalid.");

        Set<Developer> developers = new HashSet<>(developerRepository.findAllById(developersId));
        if (developers.size() != developersId.size())
            throw new APIException("One or more developer IDs are invalid.");

        Publisher publisher = publisherRepository.findById(publisherId)
                .orElseThrow(() -> new APIException("No publisher found!"));

        List<Product> existing = productRepository.findByProductName(productDTO.getProductName());
        if (!existing.isEmpty())
            throw new APIException("Product already exists!");

        // 2. Build & save Product
        Product product = modelMapper.map(productDTO, Product.class);
        product.setCategories(categories);
        product.setDevelopers(developers);
        product.setPublisher(publisher);
        product.setGenres(genres);
        product.setDescription(productDTO.getDescription());
        product.setDiscount(productDTO.getDiscount());
        product.setReservedQuantity(0L);
        product.setWindows(productDTO.isWindows());
        product.setLinux(productDTO.isLinux());
        product.setMac(productDTO.isMac());
        product.setSpecialPrice(calculateSpecialPrice(product.getPrice(), product.getDiscount()));

        // 3. Upload thumbnail
        if (thumbnail != null && !thumbnail.isEmpty()) {
            String thumbnailUrl = fileService.uploadImage(thumbnail);
            product.setThumbnail(thumbnailUrl);
        } else {
            product.setThumbnail("default.png");
        }

        Product savedProduct = productRepository.save(product);

        // 4. Upload description images → game_images table
        if (descriptionImages != null) {
            List<GameImage> gameImages = new ArrayList<>();
            int order = 0;
            for (MultipartFile imgFile : descriptionImages) {
                if (imgFile == null || imgFile.isEmpty())
                    continue;
                String imgUrl = fileService.uploadImage(imgFile);
                GameImage gameImage = new GameImage();
                gameImage.setImageUrl(imgUrl);
                gameImage.setDisplayOrder(order++);
                gameImage.setProduct(savedProduct);
                gameImages.add(gameImage);
            }
            gameImageRepository.saveAll(gameImages);
        }

        return modelMapper.map(savedProduct, ProductDTO.class);
    }

    @Override
    public ProductResponse getAllProducts(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder,
            String category, String keyword, String genre) {
        Sort sortInfo = sortOrder.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(pageNumber, pageSize, sortInfo);
        Specification<Product> specification = Specification.where(null);

        if (keyword != null && !keyword.isEmpty()) {
            specification = specification.and(((root, query, criteriaBuilder) -> criteriaBuilder
                    .like(criteriaBuilder.lower(root.get("productName")), "%" + keyword.toLowerCase() + "%")));
        }

        if (category != null && !category.isEmpty()) {
            specification = specification.and((root, query, criteriaBuilder) -> {
                query.distinct(true);
                Join<Product, Category> categoryJoin = root.join("categories");

                return criteriaBuilder.equal(criteriaBuilder.lower(categoryJoin.get("categoryName")),
                        category.toLowerCase());
            });
        }

        if (genre != null && !genre.isEmpty()) {
            specification = specification.and((root, query, criteriaBuilder) -> {
                query.distinct(true);
                Join<Product, Genre> genreJoin = root.join("genres");

                return criteriaBuilder.equal(criteriaBuilder.lower(genreJoin.get("genreName")),
                        genre.toLowerCase());
            });
        }

        Page<Product> productPage = productRepository.findAll(specification, pageable);

        if (productPage.isEmpty())
            throw new APIException("No product found!");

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
    @Cacheable(value = "products", key = "#productId")
    public ProductDTO getProduct(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));
        ProductDTO productDTO = modelMapper.map(product, ProductDTO.class);
        return productDTO;
    }

    public String constructImage(String imageName) {
        return imageBaseURL.endsWith("/") ? imageBaseURL + imageName : imageBaseURL + "/" + imageName;
    }

    @Override
    public ProductResponse searchByCategoryId(Long categoryId, Integer pageNumber, Integer pageSize, String sortBy,
            String sortOrder) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category", "categoryId", categoryId));

        Sort sortInfo = sortOrder.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(pageNumber, pageSize, sortInfo);

        Page<Product> productPage = productRepository.findByCategoriesCategoryId(categoryId, pageable);
        if (productPage.isEmpty())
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
    public ProductResponse searchByKeyword(String keyword, Integer pageNumber, Integer pageSize, String sortBy,
            String sortOrder) {
        Sort sortInfo = sortOrder.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(pageNumber, pageSize, sortInfo);
        Page<Product> productPage = productRepository
                .findByProductNameLikeIgnoreCase('%' + keyword + '%', pageable);

        if (productPage.isEmpty())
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
    @PreAuthorize("hasRole('ADMIN')")
    @CacheEvict(value = "products", key = "#productId")
    public ProductDTO updateProductById(Long productId, ProductDTO productDTO) {
        Product productWithId = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));

        productWithId.setProductName(productDTO.getProductName());
        productWithId.setDescription(productDTO.getDescription());
        productWithId.setPrice(productDTO.getPrice());
        productWithId.setDiscount(productDTO.getDiscount());
        productWithId.setQuantity(productDTO.getQuantity());
        BigDecimal specialPrice = calculateSpecialPrice(productWithId.getPrice(), productWithId.getDiscount());
        productWithId.setSpecialPrice(specialPrice);

        productRepository.save(productWithId);

        List<Cart> carts = cartRepository.findCartsByProductId(productId);
        carts.forEach(cart -> {
            cartService.updateProductInCart(cart.getCartId(), productId);
        });

        return modelMapper.map(productWithId, ProductDTO.class);
    }

    @Override
    @CacheEvict(value = "products", key = "#productId")
    public ProductDTO deleteProductById(Long productId) {
        Product deletedProduct = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));
        productRepository.delete(deletedProduct);

        List<Cart> carts = cartRepository.findCartsByProductId(productId);

        carts.forEach(cart -> {
            cartService.deleteProduct(cart.getCartId(), productId);
        });

        return modelMapper.map(deletedProduct, ProductDTO.class);
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    @CacheEvict(value = "products", key = "#productId")
    public ProductDTO updateProductImage(Long productId, MultipartFile file) throws IOException {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));
        String imageURL = fileService.uploadImage(file);
        product.setThumbnail(imageURL);
        productRepository.save(product);
        return modelMapper.map(product, ProductDTO.class);
    }

    private BigDecimal calculateSpecialPrice(BigDecimal price, BigDecimal discount) {
        if (price == null)
            return BigDecimal.ZERO;
        if (discount == null || discount.compareTo(BigDecimal.ZERO) == 0)
            return price;
        BigDecimal discountFactor = discount.divide(BigDecimal.valueOf(100), 10, RoundingMode.HALF_UP);
        return price.subtract(price.multiply(discountFactor)).setScale(4, RoundingMode.HALF_UP);
    }

    @Override
    public List<TopProductResponse> getTopProduct(int limit) {
        List<TopProductProjection> topProductList = productRepository.findTopProduct(limit);
        List<TopProductResponse> topProductDTOs = topProductList.stream().map(
                (p) -> new TopProductResponse(p.getProductId(), p.getProductName(), p.getSold())).toList();

        return topProductDTOs;
    }
}
