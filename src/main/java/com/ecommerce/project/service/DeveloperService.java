package com.ecommerce.project.service;

import com.ecommerce.project.dto.DeveloperResponse;

public interface DeveloperService {
    public DeveloperResponse getAllDeveloper(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder);
}
