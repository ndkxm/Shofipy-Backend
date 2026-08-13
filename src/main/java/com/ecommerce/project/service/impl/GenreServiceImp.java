package com.ecommerce.project.service.impl;

import java.util.List;

import org.modelmapper.ModelMapper;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.ecommerce.project.dto.GenreDTO;
import com.ecommerce.project.dto.GenreResponse;
import com.ecommerce.project.entity.Genre;
import com.ecommerce.project.exception.APIException;
import com.ecommerce.project.exception.ResourceNotFoundException;
import com.ecommerce.project.repository.GenreRepository;
import com.ecommerce.project.service.CloudinaryService;
import com.ecommerce.project.service.GenreService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class GenreServiceImp implements GenreService {

    private final GenreRepository genreRepository;

    private final ModelMapper modelMapper;

    private final CloudinaryService cloudinaryService;

    @Override
    @Cacheable(value = "genres", key = "#pageNumber + '-' + #pageSize + '-' + #sortBy + '-' + #sortOrder")
    public GenreResponse getAllGenre(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder) {

        Sort sortInfo =  sortOrder.equalsIgnoreCase("asc")
                        ? Sort.by(sortBy).ascending()
                        : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(pageNumber, pageSize, sortInfo);
        Page<Genre> genrePage = genreRepository.findAll(pageable);

        List<Genre> genres = genrePage.getContent();
        if(genres.isEmpty()) {
            throw new APIException("No Genre found");
        }
        List<GenreDTO> genreDTOS = genres.stream()
                .map(genre -> modelMapper.map(genre, GenreDTO.class)).toList();
        GenreResponse genreResponse = new GenreResponse();

        genreResponse.setContent(genreDTOS);
        genreResponse.setPageNumber(pageNumber);
        genreResponse.setPageSize(pageSize);
        genreResponse.setTotalPages(genrePage.getTotalPages());
        genreResponse.setTotalElements(genrePage.getTotalElements());
        genreResponse.setLastPage(genrePage.isLast());

        return genreResponse;
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    @CacheEvict(value = "genres", key = "'all'")
    public GenreDTO createGenre(GenreDTO genreDTO) {
        if(genreRepository.findByGenreName(genreDTO.getGenreName()) != null){
            throw new APIException("This genre already existed!");
        }
        Genre genre = modelMapper.map(genreDTO, Genre.class);
        Genre saved = genreRepository.save(genre);
        return modelMapper.map(saved, GenreDTO.class);
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    @CacheEvict(value = "genres", key = "'all'")
    public GenreDTO updateGenre(Long genreId, GenreDTO genreDTO) {
        Genre genre = genreRepository.findById(genreId)
                .orElseThrow(() -> new ResourceNotFoundException("Genre", "genreId", genreId));
        genre.setGenreName(genreDTO.getGenreName());
        if (genreDTO.getImage() != null && !genreDTO.getImage().isBlank()) {
            genre.setImage(genreDTO.getImage());
        }
        Genre saved = genreRepository.save(genre);
        return modelMapper.map(saved, GenreDTO.class);
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    @CacheEvict(value = "genres", key = "'all'")
    public String deleteGenre(Long genreId) {
        Genre genre = genreRepository.findById(genreId)
                .orElseThrow(() -> new ResourceNotFoundException("Genre", "genreId", genreId));
        genreRepository.delete(genre);
        return "Delete GenreId: " + genreId + " Successfully";
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    @CacheEvict(value = "genres", key = "'all'")
    public GenreDTO uploadGenreImage(Long genreId, MultipartFile file) {
        Genre genre = genreRepository.findById(genreId)
                .orElseThrow(() -> new ResourceNotFoundException("Genre", "genreId", genreId));
        String imageUrl = cloudinaryService.upload(file);
        genre.setImage(imageUrl);
        genreRepository.save(genre);
        return modelMapper.map(genre, GenreDTO.class);
    }

}
