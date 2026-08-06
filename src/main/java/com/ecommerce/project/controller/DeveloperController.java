package com.ecommerce.project.controller;

import static com.ecommerce.project.config.AppConstant.PAGE_NUMBER;
import static com.ecommerce.project.config.AppConstant.PAGE_SIZE;
import static com.ecommerce.project.config.AppConstant.SORT_DEVELOPERS_BY;
import static com.ecommerce.project.config.AppConstant.SORT_ORDER;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.ecommerce.project.dto.DeveloperDTO;
import com.ecommerce.project.dto.DeveloperResponse;
import com.ecommerce.project.service.DeveloperService;

import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class DeveloperController {

    private final DeveloperService developerService;

    @GetMapping("/public/developers")
    @Operation(description = "Get All Developers")
    public ResponseEntity<DeveloperResponse> getAllDeveloper(
            @RequestParam(name = "pageNumber", defaultValue = PAGE_NUMBER, required = false) Integer pageNumber,
            @RequestParam(name = "pageSize", defaultValue = PAGE_SIZE, required = false) Integer pageSize,
            @RequestParam(name = "sortBy", defaultValue = SORT_DEVELOPERS_BY) String sortBy,
            @RequestParam(name = "sortOrder", defaultValue = SORT_ORDER) String sortOrder) {
        DeveloperResponse response = developerService.getAllDeveloper(pageNumber, pageSize, sortBy, sortOrder);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/admin/developer")
    @Operation(description = "Create Developer")
    public ResponseEntity<DeveloperDTO> createDeveloper(@RequestBody DeveloperDTO developerDTO) {
        DeveloperDTO created = developerService.createDeveloper(developerDTO);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @PutMapping("/admin/developer/{developerId}")
    @Operation(description = "Update Developer")
    public ResponseEntity<DeveloperDTO> updateDeveloper(
            @PathVariable Long developerId,
            @RequestBody DeveloperDTO developerDTO) {
        DeveloperDTO updated = developerService.updateDeveloper(developerId, developerDTO);
        return new ResponseEntity<>(updated, HttpStatus.OK);
    }

    @DeleteMapping("/admin/developer/{developerId}")
    @Operation(description = "Delete Developer")
    public ResponseEntity<String> deleteDeveloper(@PathVariable Long developerId) {
        String msg = developerService.deleteDeveloper(developerId);
        return new ResponseEntity<>(msg, HttpStatus.OK);
    }

    @PutMapping(value = "/admin/developer/{developerId}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(description = "Upload Developer Image")
    public ResponseEntity<DeveloperDTO> uploadDeveloperImage(
            @PathVariable Long developerId,
            @RequestParam("file") MultipartFile file) {
        DeveloperDTO updated = developerService.uploadDeveloperImage(developerId, file);
        return new ResponseEntity<>(updated, HttpStatus.OK);
    }
}
