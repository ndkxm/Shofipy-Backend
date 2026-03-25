package com.ecommerce.project.model;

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

import java.util.ArrayList;
import java.util.List;

@Entity(name = "products")
@Data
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

    private String image;

    @NotBlank
    @Size(min = 10, message = "Product's description must contain at least 2 characters!")
    private String description;

    @Min(value = 1, message = "Product's quantity must at least 1!")
    private Long quantity;

    @Min(value = 0, message = "Products's price must not negative or blank!")
    private double price;

    private double discount;

    private double specialPrice;

    @ManyToOne
    @JoinColumn(name = "category_id")
    private Category category;

    @ManyToOne
    @JoinColumn(name = "seller_id")
    private User user;

    @OneToMany(mappedBy = "product" , cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    private List<CartItem> products = new ArrayList<>();

}
