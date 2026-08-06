package com.ecommerce.project.service;

import com.ecommerce.project.dto.GenreDTO;
import com.ecommerce.project.dto.GenreResponse;
import org.springframework.web.multipart.MultipartFile;

public interface GenreService {
    public GenreResponse getAllGenre(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder);
    public GenreDTO createGenre(GenreDTO genreDTO);
    public GenreDTO updateGenre(Long genreId, GenreDTO genreDTO);
    public String deleteGenre(Long genreId);
    public GenreDTO uploadGenreImage(Long genreId, MultipartFile file);
}
