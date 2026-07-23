package com.ecommerce.project.repository;

import com.ecommerce.project.entity.GameImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GameImageRepository extends JpaRepository<GameImage, Long> {

    List<GameImage> findByProductProductIdOrderByDisplayOrder(Long productId);

    Optional<GameImage> findByImageIdAndProductProductId(Long imageId, Long productId);

    int countByProductProductId(Long productId);
}
