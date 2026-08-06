package com.ecommerce.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.ecommerce.project.entity.GameKey;
import com.ecommerce.project.entity.GameKeyStatus;


@Repository
public interface GameKeyRepository extends JpaRepository<GameKey, Long> {
    @Query(value = """
            SELECT * FROM game_keys gk
            WHERE gk.status = :status AND gk.product_id = :productId
            ORDER BY gk.game_key_id
            LIMIT 1
            FOR UPDATE
            """, nativeQuery = true)
    public GameKey findFirstByStatusdAndProductId(@Param("status") String status,
            @Param("productId") Long productId);
}
