package com.ecommerce.project.controller;

import static com.ecommerce.project.config.AppConstant.PAGE_NUMBER;
import static com.ecommerce.project.config.AppConstant.PAGE_SIZE;
import static com.ecommerce.project.config.AppConstant.SORT_GENRES_BY;
import static com.ecommerce.project.config.AppConstant.SORT_ORDER;
import static com.ecommerce.project.config.AppConstant.SORT_PUBLISHERS_BY;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ecommerce.project.dto.GenreResponse;
import com.ecommerce.project.dto.PublisherResponse;
import com.ecommerce.project.service.PublisherService;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class PublisherController {
    
    private final PublisherService publisherService;

    @GetMapping("/public/publishers")
    public ResponseEntity<PublisherResponse> getAllGenres(
            @RequestParam(name = "pageNumber", defaultValue = PAGE_NUMBER, required = false) Integer pageNumber,
            @RequestParam(name = "pageSize", defaultValue = PAGE_SIZE, required = false) Integer pageSize,
            @RequestParam(name = "sortBy", defaultValue = SORT_PUBLISHERS_BY) String sortBy,
            @RequestParam(name = "sortOrder", defaultValue = SORT_ORDER) String sortOrder) {
        PublisherResponse response = publisherService.getAllPublisher(pageNumber, pageSize, sortBy, sortOrder);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
