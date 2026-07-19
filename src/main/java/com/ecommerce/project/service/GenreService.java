package com.ecommerce.project.service;

import com.ecommerce.project.dto.GenreResponse;
import com.ecommerce.project.entity.Genre;

public interface GenreService {
    public GenreResponse getAllGenre(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder);
}
