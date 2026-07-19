package com.ecommerce.project.controller;

import org.springframework.web.bind.annotation.RestController;

import com.ecommerce.project.dto.GenreDTO;
import com.ecommerce.project.dto.GenreResponse;
import com.ecommerce.project.service.GenreService;

import jakarta.annotation.Generated;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;

import static com.ecommerce.project.config.AppConstant.PAGE_NUMBER;
import static com.ecommerce.project.config.AppConstant.PAGE_SIZE;
import static com.ecommerce.project.config.AppConstant.SORT_CATEGORIES_BY;
import static com.ecommerce.project.config.AppConstant.SORT_GENRES_BY;
import static com.ecommerce.project.config.AppConstant.SORT_ORDER;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class GenreController {

    private final GenreService genreService;

    @GetMapping("/public/genres")
    public ResponseEntity<GenreResponse> getAllGenres(
            @RequestParam(name = "pageNumber", defaultValue = PAGE_NUMBER, required = false) Integer pageNumber,
            @RequestParam(name = "pageSize", defaultValue = PAGE_SIZE, required = false) Integer pageSize,
            @RequestParam(name = "sortBy", defaultValue = SORT_GENRES_BY) String sortBy,
            @RequestParam(name = "sortOrder", defaultValue = SORT_ORDER) String sortOrder
    ) {
        GenreResponse response = genreService.getAllGenre(pageNumber, pageSize, sortBy, sortOrder);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

}