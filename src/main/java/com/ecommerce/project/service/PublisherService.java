package com.ecommerce.project.service;

import com.ecommerce.project.dto.GenreResponse;
import com.ecommerce.project.dto.PublisherResponse;

public interface PublisherService {
    public PublisherResponse getAllPublisher(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder);
}
