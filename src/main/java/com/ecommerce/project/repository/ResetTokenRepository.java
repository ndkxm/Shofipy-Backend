package com.ecommerce.project.repository;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.ecommerce.project.entity.ResetToken;

@Repository
public interface ResetTokenRepository extends JpaRepository<ResetToken, Long>{

    Optional<ResetToken> findByToken(String token);

    void deleteAllByExpiresAtBefore(LocalDateTime now);
    
}
