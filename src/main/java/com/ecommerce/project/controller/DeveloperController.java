package com.ecommerce.project.controller;

import static com.ecommerce.project.config.AppConstant.PAGE_NUMBER;
import static com.ecommerce.project.config.AppConstant.PAGE_SIZE;
import static com.ecommerce.project.config.AppConstant.SORT_DEVELOPERS_BY;
import static com.ecommerce.project.config.AppConstant.SORT_ORDER;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ecommerce.project.dto.DeveloperResponse;
import com.ecommerce.project.dto.PublisherResponse;
import com.ecommerce.project.repository.DeveloperRepository;
import com.ecommerce.project.service.DeveloperService;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class DeveloperController {

    private final DeveloperRepository developerRepository;

    private final DeveloperService developerService;

    @GetMapping("/public/developers")
    public ResponseEntity<DeveloperResponse> getAllDeveloper(
            @RequestParam(name = "pageNumber", defaultValue = PAGE_NUMBER, required = false) Integer pageNumber,
            @RequestParam(name = "pageSize", defaultValue = PAGE_SIZE, required = false) Integer pageSize,
            @RequestParam(name = "sortBy", defaultValue = SORT_DEVELOPERS_BY) String sortBy,
            @RequestParam(name = "sortOrder", defaultValue = SORT_ORDER) String sortOrder) {
        DeveloperResponse response = developerService.getAllDeveloper(pageNumber, pageSize, sortBy, sortOrder);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
