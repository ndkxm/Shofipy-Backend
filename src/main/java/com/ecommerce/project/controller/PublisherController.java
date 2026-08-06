package com.ecommerce.project.controller;

import static com.ecommerce.project.config.AppConstant.PAGE_NUMBER;
import static com.ecommerce.project.config.AppConstant.PAGE_SIZE;
import static com.ecommerce.project.config.AppConstant.SORT_ORDER;
import static com.ecommerce.project.config.AppConstant.SORT_PUBLISHERS_BY;

import com.ecommerce.project.repository.PublisherRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.ecommerce.project.dto.PublisherDTO;
import com.ecommerce.project.dto.PublisherResponse;
import com.ecommerce.project.exception.APIException;
import com.ecommerce.project.service.PublisherService;

import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class PublisherController {
    
    private final PublisherRepository publisherRepository;
    private final PublisherService publisherService;


    @GetMapping("/public/publishers")
    @Operation(description = "Get All Publishers")
    public ResponseEntity<PublisherResponse> getAllPublishers(
            @RequestParam(name = "pageNumber", defaultValue = PAGE_NUMBER, required = false) Integer pageNumber,
            @RequestParam(name = "pageSize", defaultValue = PAGE_SIZE, required = false) Integer pageSize,
            @RequestParam(name = "sortBy", defaultValue = SORT_PUBLISHERS_BY) String sortBy,
            @RequestParam(name = "sortOrder", defaultValue = SORT_ORDER) String sortOrder) {
        PublisherResponse response = publisherService.getAllPublisher(pageNumber, pageSize, sortBy, sortOrder);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/admin/publisher")
    @Operation(description = "Create Publisher")
    public ResponseEntity<PublisherDTO> createPublisher(@RequestBody PublisherDTO publisherDTO) {
        if(publisherRepository.findByPublisherName(publisherDTO.getPublisherName()) != null) {
            throw new APIException("Publisher already existed!");
        }
        PublisherDTO created = publisherService.createPublisher(publisherDTO);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @PutMapping("/admin/publisher/{publisherId}")
    @Operation(description = "Update Publisher")
    public ResponseEntity<PublisherDTO> updatePublisher(
            @PathVariable Long publisherId,
            @RequestBody PublisherDTO publisherDTO) {
        PublisherDTO updated = publisherService.updatePublisher(publisherId, publisherDTO);
        return new ResponseEntity<>(updated, HttpStatus.OK);
    }

    @DeleteMapping("/admin/publisher/{publisherId}")
    @Operation(description = "Delete Publisher")
    public ResponseEntity<String> deletePublisher(@PathVariable Long publisherId) {
        String msg = publisherService.deletePublisher(publisherId);
        return new ResponseEntity<>(msg, HttpStatus.OK);
    }

    @PutMapping(value = "/admin/publisher/{publisherId}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(description = "Upload Publisher Image")
    public ResponseEntity<PublisherDTO> uploadPublisherImage(
            @PathVariable Long publisherId,
            @RequestParam("file") MultipartFile file) {
        PublisherDTO updated = publisherService.uploadPublisherImage(publisherId, file);
        return new ResponseEntity<>(updated, HttpStatus.OK);
    }
}
