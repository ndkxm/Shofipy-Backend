package com.ecommerce.project.repository;

import java.util.Set;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.ecommerce.project.entity.Genre;

@Repository
public interface GenreRepository extends JpaRepository<Genre, Long> {

    Genre findByGenreName(String genreName);
    
}
