package com.ecommerce.project.repository;

import com.ecommerce.project.dto.ProductDTO;
import com.ecommerce.project.dto.projection.TopProductProjection;
import com.ecommerce.project.entity.Category;
import com.ecommerce.project.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {
    Page<Product> findByCategoriesCategoryId(Long categoryId, Pageable pageable);

    Page<Product> findByProductNameLikeIgnoreCase(String keyword, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM products p WHERE p.productId = ?1")
    Optional<Product> findByProductIdForUpdate(Long productId);

    Long countByQuantityLessThan(int i);

    @Query(value = """
                SELECT p.product_id, p.product_name,
                SUM(oi.quantity) AS sold
                FROM products p
                JOIN order_item oi 
                    ON p.product_id = oi.product_id
                JOIN orders o 
                    ON oi.order_id = o.order_id
                WHERE o.order_status IN ('PAID', 'DELIVERED')
                GROUP BY p.product_id, p.product_name
                ORDER BY sold DESC
                LIMIT :limit
            """, nativeQuery = true)
    List<TopProductProjection> findTopProduct(int limit);

    List<Product> findByProductName(String productName);
}
