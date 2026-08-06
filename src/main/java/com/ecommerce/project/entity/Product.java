package com.ecommerce.project.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity(name = "products")
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "products")
@ToString
@Getter
@Setter
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long productId;

    @NotBlank
    @Size(min = 2, message = "Product's name must contain at least 2 characters!")
    private String productName;

    @Column(columnDefinition = "TEXT")
    private String thumbnail;

    @OneToMany(
            mappedBy = "product",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY
    )
    @OrderBy("displayOrder ASC")
    private List<GameImage> gameImages = new ArrayList<>();

    @Column(columnDefinition = "TEXT")
    private String description;

    @Min(value = 1, message = "Product's quantity must at least 1!")
    private Long quantity;

    @Min(value = 0, message = "Products's price must not negative or blank!")
    @Column(precision = 19, scale = 4)
    private BigDecimal price;

    @Column(precision = 19, scale = 4)
    private BigDecimal discount;

    @Column(precision = 19, scale = 4)
    private BigDecimal specialPrice;

    private Long reservedQuantity = 0L;

    private LocalDate releaseDate;

    @OneToMany(mappedBy = "product", cascade = { CascadeType.PERSIST, CascadeType.MERGE })
    private List<CartItem> products = new ArrayList<>();

    @ManyToMany
    @JoinTable(name = "product_developers", joinColumns = @JoinColumn(name = "product_id"), inverseJoinColumns = @JoinColumn(name = "developer_id"))
    private Set<Developer> developers = new HashSet<>();

    @ManyToMany
    @JoinTable(name = "product_genres", joinColumns = @JoinColumn(name = "product_id"), inverseJoinColumns = @JoinColumn(name = "genre_id"))
    private Set<Genre> genres = new HashSet<>();

    @ManyToOne
    @JoinColumn(name = "publisher_id")
    private Publisher publisher;

    @ManyToMany
    @JoinTable(name = "product_categories", joinColumns = @JoinColumn(name = "product_id"), inverseJoinColumns = @JoinColumn(name = "category_id"))
    private Set<Category> categories = new HashSet<>();

    @OneToMany(mappedBy = "product")
    private Set<GameKey> gameKeys;

    private boolean windows;

    private boolean mac;

    private boolean linux;

}
