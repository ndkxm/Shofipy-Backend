package com.ecommerce.project.service;

import com.ecommerce.project.dto.PublisherDTO;
import com.ecommerce.project.dto.PublisherResponse;
import org.springframework.web.multipart.MultipartFile;

public interface PublisherService {
    public PublisherResponse getAllPublisher(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder);
    public PublisherDTO createPublisher(PublisherDTO publisherDTO);
    public PublisherDTO updatePublisher(Long publisherId, PublisherDTO publisherDTO);
    public String deletePublisher(Long publisherId);
    public PublisherDTO uploadPublisherImage(Long publisherId, MultipartFile file);
}
