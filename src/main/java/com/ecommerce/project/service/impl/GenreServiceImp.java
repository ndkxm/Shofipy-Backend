package com.ecommerce.project.service.impl;

import java.util.List;

import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import com.ecommerce.project.dto.CartDTO;
import com.ecommerce.project.dto.CategoryDTO;
import com.ecommerce.project.dto.CategoryResponse;
import com.ecommerce.project.dto.GenreDTO;
import com.ecommerce.project.dto.GenreResponse;
import com.ecommerce.project.dto.ProductDTO;
import com.ecommerce.project.entity.Genre;
import com.ecommerce.project.exception.APIException;
import com.ecommerce.project.repository.GenreRepository;
import com.ecommerce.project.service.GenreService;

import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class GenreServiceImp implements GenreService {

    private final GenreRepository genreRepository;

    private final ModelMapper modelMapper;

    @Override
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
    
}
