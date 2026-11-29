package com.ecommerce.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;

import com.ecommerce.project.dto.ProductDTO;
import com.ecommerce.project.entity.Category;
import com.ecommerce.project.entity.Developer;
import com.ecommerce.project.entity.Genre;
import com.ecommerce.project.entity.Product;
import com.ecommerce.project.entity.Publisher;
import com.ecommerce.project.exception.APIException;
import com.ecommerce.project.repository.CategoryRepository;
import com.ecommerce.project.repository.DeveloperRepository;
import com.ecommerce.project.repository.GenreRepository;
import com.ecommerce.project.repository.ProductRepository;
import com.ecommerce.project.repository.PublisherRepository;
import com.ecommerce.project.service.impl.ProductServiceImp;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ModelMapper modelMapper;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private DeveloperRepository developerRepository;

    @Mock
    private GenreRepository genreRepository;

    @Mock
    private PublisherRepository publisherRepository;

    @InjectMocks
    private ProductServiceImp productService;

    private ProductDTO productDTO;
    private Product product;

    private Category category;
    private Genre genre;
    private Developer developer;
    private Publisher publisher;

    @BeforeEach
    void setUp() {
        productDTO = createProductDTO();
        product = createProduct();

        category = new Category();
        category.setCategoryId(1L);

        genre = new Genre();
        genre.setGenreId(1L);

        developer = new Developer();
        developer.setDeveloperId(1L);

        publisher = new Publisher();
        publisher.setPublisherId(1L);
    }

    @Test
    void shouldCreateProduct() {

        // Arrange
        when(categoryRepository.findAllById(productDTO.getCategoriesId()))
                .thenReturn(List.of(category));

        when(genreRepository.findAllById(productDTO.getGenresId()))
                .thenReturn(List.of(genre));

        when(developerRepository.findAllById(productDTO.getDevelopersId()))
                .thenReturn(List.of(developer));

        when(publisherRepository.findById(productDTO.getPublisherId()))
                .thenReturn(Optional.of(publisher));

        when(productRepository.findByProductName(productDTO.getProductName()))
                .thenReturn(new ArrayList<>());

        when(modelMapper.map(productDTO, Product.class))
                .thenReturn(product);

        when(modelMapper.map(product, ProductDTO.class))
                .thenReturn(productDTO);

        // Act
        ProductDTO result = productService.addProduct(productDTO);

        // Assert
        assertEquals(productDTO, result);

        verify(productRepository).save(product);
    }

    @Test
    void shouldThrowExceptionWhenCategoryIdIsInvalid() {

        when(categoryRepository.findAllById(productDTO.getCategoriesId()))
                .thenReturn(new ArrayList<>());

        APIException exception = assertThrows(
                APIException.class,
                () -> productService.addProduct(productDTO)
        );

        assertEquals(
                "One or more category IDs are invalid.",
                exception.getMessage()
        );

        verify(productRepository, never())
                .save(org.mockito.ArgumentMatchers.any(Product.class));
    }

    @Test
    void shouldThrowExceptionWhenGenreIdIsInvalid() {

        when(categoryRepository.findAllById(productDTO.getCategoriesId()))
                .thenReturn(List.of(category));

        when(genreRepository.findAllById(productDTO.getGenresId()))
                .thenReturn(new ArrayList<>());

        APIException exception = assertThrows(
                APIException.class,
                () -> productService.addProduct(productDTO)
        );

        assertEquals(
                "One or more genre IDs are invalid.",
                exception.getMessage()
        );

        verify(productRepository, never())
                .save(org.mockito.ArgumentMatchers.any(Product.class));
    }

    @Test
    void shouldThrowExceptionWhenDeveloperIdIsInvalid() {

        when(categoryRepository.findAllById(productDTO.getCategoriesId()))
                .thenReturn(List.of(category));

        when(genreRepository.findAllById(productDTO.getGenresId()))
                .thenReturn(List.of(genre));

        when(developerRepository.findAllById(productDTO.getDevelopersId()))
                .thenReturn(new ArrayList<>());

        APIException exception = assertThrows(
                APIException.class,
                () -> productService.addProduct(productDTO)
        );

        assertEquals(
                "One or more developer IDs are invalid.",
                exception.getMessage()
        );

        verify(productRepository, never())
                .save(org.mockito.ArgumentMatchers.any(Product.class));
    }

    @Test
    void shouldThrowExceptionWhenPublisherDoesNotExist() {

        when(categoryRepository.findAllById(productDTO.getCategoriesId()))
                .thenReturn(List.of(category));

        when(genreRepository.findAllById(productDTO.getGenresId()))
                .thenReturn(List.of(genre));

        when(developerRepository.findAllById(productDTO.getDevelopersId()))
                .thenReturn(List.of(developer));

        when(publisherRepository.findById(productDTO.getPublisherId()))
                .thenReturn(Optional.empty());

        APIException exception = assertThrows(
                APIException.class,
                () -> productService.addProduct(productDTO)
        );

        assertEquals(
                "No publisher found!",
                exception.getMessage()
        );

        verify(productRepository, never())
                .save(org.mockito.ArgumentMatchers.any(Product.class));
    }

    @Test
    void shouldThrowExceptionWhenProductAlreadyExists() {

        when(categoryRepository.findAllById(productDTO.getCategoriesId()))
                .thenReturn(List.of(category));

        when(genreRepository.findAllById(productDTO.getGenresId()))
                .thenReturn(List.of(genre));

        when(developerRepository.findAllById(productDTO.getDevelopersId()))
                .thenReturn(List.of(developer));

        when(publisherRepository.findById(productDTO.getPublisherId()))
                .thenReturn(Optional.of(publisher));

        when(productRepository.findByProductName(productDTO.getProductName()))
                .thenReturn(new ArrayList<>(java.util.List.of(product)));

        APIException exception = assertThrows(
                APIException.class,
                () -> productService.addProduct(productDTO)
        );

        assertEquals(
                "Product already exists!",
                exception.getMessage()
        );

        verify(productRepository, never())
                .save(org.mockito.ArgumentMatchers.any(Product.class));
    }

    @Test
    void shouldCalculateSpecialPriceCorrectly() {

        productDTO.setPrice(new BigDecimal("100.00"));
        productDTO.setDiscount(new BigDecimal("20.00"));

        product.setPrice(new BigDecimal("100.00"));
        product.setDiscount(new BigDecimal("20.00"));

        when(categoryRepository.findAllById(productDTO.getCategoriesId()))
                .thenReturn(List.of(category));

        when(genreRepository.findAllById(productDTO.getGenresId()))
                .thenReturn(List.of(genre));

        when(developerRepository.findAllById(productDTO.getDevelopersId()))
                .thenReturn(List.of(developer));

        when(publisherRepository.findById(productDTO.getPublisherId()))
                .thenReturn(Optional.of(publisher));

        when(productRepository.findByProductName(productDTO.getProductName()))
                .thenReturn(new ArrayList<>());

        when(modelMapper.map(productDTO, Product.class))
                .thenReturn(product);

        when(modelMapper.map(product, ProductDTO.class))
                .thenReturn(productDTO);

        ProductDTO result = productService.addProduct(productDTO);

        assertEquals(
                new BigDecimal("80.0000"),
                product.getSpecialPrice()
        );

        assertEquals(productDTO, result);

        verify(productRepository).save(product);
    }

    private static Product createProduct() {

        Product product = new Product();

        product.setProductId(1L);
        product.setProductName("Elden Ring");
        product.setQuantity(100L);
        product.setPrice(new BigDecimal("59.99"));
        product.setDiscount(BigDecimal.ZERO);
        product.setReservedQuantity(0L);

        return product;
    }

    private static ProductDTO createProductDTO() {

        ProductDTO productDTO = new ProductDTO();

        productDTO.setProductId(1L);
        productDTO.setProductName("Elden Ring");
        productDTO.setQuantity(100L);
        productDTO.setPrice(new BigDecimal("59.99"));
        productDTO.setDiscount(BigDecimal.ZERO);

        Set<Long> categoryIds = new HashSet<>();
        categoryIds.add(1L);
        productDTO.setCategoriesId(categoryIds);

        Set<Long> genreIds = new HashSet<>();
        genreIds.add(1L);
        productDTO.setGenresId(genreIds);

        Set<Long> developerIds = new HashSet<>();
        developerIds.add(1L);
        productDTO.setDevelopersId(developerIds);

        productDTO.setPublisherId(1L);

        productDTO.setWindows(true);
        productDTO.setLinux(false);
        productDTO.setMac(false);

        return productDTO;
    }
}