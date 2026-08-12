package com.ecommerce.project.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.ecommerce.project.entity.GameKey;
import com.ecommerce.project.entity.GameKeyStatus;

import java.util.List;

@Repository
public interface GameKeyRepository extends JpaRepository<GameKey, Long> {

    // Used by order service to claim a key
    @Query(value = """
            SELECT * FROM game_keys gk
            WHERE gk.status = :status AND gk.product_id = :productId
            ORDER BY gk.game_key_id
            LIMIT 1
            FOR UPDATE
            """, nativeQuery = true)
    GameKey findFirstByStatusdAndProductId(@Param("status") String status,
            @Param("productId") Long productId);

    // Check duplicate before insert
    boolean existsByKeyCode(String keyCode);

    // Paginated list for admin view
    Page<GameKey> findByProductProductIdOrderByGameKeyIdDesc(Long productId, Pageable pageable);

    // Stats per product
    long countByProductProductId(Long productId);

    long countByProductProductIdAndStatus(Long productId, GameKeyStatus status);

    // Fetch only AVAILABLE keys for a product (for bulk-delete safety check)
    List<GameKey> findByGameKeyIdInAndStatus(List<Long> keyIds, GameKeyStatus status);
}
