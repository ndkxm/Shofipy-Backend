package com.ecommerce.project.repository;

import com.ecommerce.project.dto.RevenueChartDTO;
import com.ecommerce.project.dto.projection.RevenueProjection;
import com.ecommerce.project.entity.Order;
import com.ecommerce.project.entity.OrderStatus;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import jakarta.persistence.LockModeType;
import org.springframework.data.repository.query.Param;
import org.springframework.data.util.Streamable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    Optional<Order> findByOrderIdAndUserUserId(Long orderId, Long userId);

    // Pessimistic lock — dùng khi xử lý webhook để tránh 2 thread cùng đọc PENDING_PAYMENT
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.orderId = :orderId")
    Optional<Order> findByIdForUpdate(@Param("orderId") Long orderId);

    @Query("SELECT o FROM Order o WHERE o.user.userId = :userId ORDER BY o.orderDate DESC, o.orderId DESC")
    List<Order> findAllByUserId(@Param("userId") Long userId);

    List<Order> findAllByUserUserIdAndOrderStatus(Long userId, OrderStatus orderStatus);

    List<Order> findAllByOrderStatusAndExpiresAtBefore(OrderStatus orderStatus, LocalDateTime expiresAt);

    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o WHERE (o.orderStatus = 'PAID' OR o.orderStatus = 'DELIVERED')")
    BigDecimal getTotalRevenue();

    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o WHERE o.orderDate BETWEEN :start AND :end AND (o.orderStatus = 'PAID' OR o.orderStatus = 'DELIVERED')")
    BigDecimal getTodayTotalRevenue(LocalDateTime start, LocalDateTime end);

    @Query("SELECT o FROM Order o JOIN o.user u WHERE " +
            "LOWER(CAST(o.orderId AS string)) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "LOWER(CAST(o.orderStatus AS string)) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
            "LOWER(u.email) LIKE LOWER(CONCAT('%', :keyword, '%'))"
        )
    Page<Order> searchOrders(@Param("keyword") String keyword, Pageable pageable);

    Long countByOrderDateBetween(LocalDateTime start, LocalDateTime end);

    Long countByOrderStatus(OrderStatus orderStatus);

    @Query(value = """
            SELECT
                TO_CHAR(DATE_TRUNC('day', order_date), 'YYYY-MM-DD') AS label,
                SUM(total_amount) AS revenue
            FROM orders
            WHERE (order_status = 'DELIVERED' OR order_status = 'PAID')
            AND order_date >= :from AND order_date < :to
            GROUP BY DATE_TRUNC('day', order_date)
            ORDER BY DATE_TRUNC('day', order_date)
                    """, nativeQuery = true)
    List<RevenueProjection> getRevenueByDay(LocalDateTime from, LocalDateTime to);

    @Query(value = """
            SELECT
                TO_CHAR(DATE_TRUNC('month', order_date), 'YYYY-MM') AS label,
                SUM(total_amount) AS revenue
            FROM orders
            WHERE (order_status = 'DELIVERED' OR order_status = 'PAID')
            AND order_date >= :from AND order_date < :to
            GROUP BY DATE_TRUNC('month', order_date)
            ORDER BY DATE_TRUNC('month', order_date)
                    """, nativeQuery = true)

    List<RevenueProjection> getRevenueByMonth(LocalDateTime from, LocalDateTime to);

    @Query(value = """
            SELECT
                TO_CHAR(DATE_TRUNC('week', order_date), 'IYYY-"W"IW') AS label,
                SUM(total_amount) AS revenue
            FROM orders
            WHERE (order_status = 'DELIVERED' OR order_status = 'PAID')
            AND order_date >= :from AND order_date < :to
            GROUP BY DATE_TRUNC('week', order_date)
            ORDER BY DATE_TRUNC('week', order_date)
                    """, nativeQuery = true)
    List<RevenueProjection> getRevenueByWeek(LocalDateTime from, LocalDateTime to);

    @Query(value = """
            SELECT EXISTS (
                SELECT 1
                FROM orders o
                JOIN order_item oi
                    ON o.order_id = oi.order_id
                WHERE o.user.userId = :userId
                  AND o.order_status = 'DELIVERED'
                  AND oi.product_id = :productId
            )
                        """, nativeQuery = true)
    Boolean checkIfUserBuyProduct(Long userId, Long productId);

    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o WHERE o.user.userId = :userId AND (o.orderStatus = 'PAID' OR o.orderStatus = 'DELIVERED')")
    BigDecimal getTotalSpentByUserId(@Param("userId") Long userId);
}
