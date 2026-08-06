package com.ecommerce.project.controller;

import org.springframework.web.bind.annotation.*;

import com.ecommerce.project.dto.GenreDTO;
import com.ecommerce.project.dto.GenreResponse;
import com.ecommerce.project.service.GenreService;

import lombok.RequiredArgsConstructor;

import static com.ecommerce.project.config.AppConstant.PAGE_NUMBER;
import static com.ecommerce.project.config.AppConstant.PAGE_SIZE;
import static com.ecommerce.project.config.AppConstant.SORT_GENRES_BY;
import static com.ecommerce.project.config.AppConstant.SORT_ORDER;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

import io.swagger.v3.oas.annotations.Operation;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class GenreController {

    private final GenreService genreService;

    @GetMapping("/public/genres")
    @Operation(description = "Get All Genres")
    public ResponseEntity<GenreResponse> getAllGenres(
            @RequestParam(name = "pageNumber", defaultValue = PAGE_NUMBER, required = false) Integer pageNumber,
            @RequestParam(name = "pageSize", defaultValue = PAGE_SIZE, required = false) Integer pageSize,
            @RequestParam(name = "sortBy", defaultValue = SORT_GENRES_BY) String sortBy,
            @RequestParam(name = "sortOrder", defaultValue = SORT_ORDER) String sortOrder
    ) {
        GenreResponse response = genreService.getAllGenre(pageNumber, pageSize, sortBy, sortOrder);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/admin/genre")
    @Operation(description = "Create Genre")
    public ResponseEntity<GenreDTO> createGenre(@RequestBody GenreDTO genreDTO) {
        GenreDTO created = genreService.createGenre(genreDTO);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @PutMapping("/admin/genre/{genreId}")
    @Operation(description = "Update Genre")
    public ResponseEntity<GenreDTO> updateGenre(
            @PathVariable Long genreId,
            @RequestBody GenreDTO genreDTO) {
        GenreDTO updated = genreService.updateGenre(genreId, genreDTO);
        return new ResponseEntity<>(updated, HttpStatus.OK);
    }

    @DeleteMapping("/admin/genre/{genreId}")
    @Operation(description = "Delete Genre")
    public ResponseEntity<String> deleteGenre(@PathVariable Long genreId) {
        String msg = genreService.deleteGenre(genreId);
        return new ResponseEntity<>(msg, HttpStatus.OK);
    }

    @PutMapping(value = "/admin/genre/{genreId}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(description = "Upload Genre Image")
    public ResponseEntity<GenreDTO> uploadGenreImage(
            @PathVariable Long genreId,
            @RequestParam("file") MultipartFile file) {
        GenreDTO updated = genreService.uploadGenreImage(genreId, file);
        return new ResponseEntity<>(updated, HttpStatus.OK);
    }

}