package com.ecommerce.project.service;

import com.ecommerce.project.dto.DeveloperDTO;
import com.ecommerce.project.dto.DeveloperResponse;
import org.springframework.web.multipart.MultipartFile;

public interface DeveloperService {
    public DeveloperResponse getAllDeveloper(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder);
    public DeveloperDTO createDeveloper(DeveloperDTO developerDTO);
    public DeveloperDTO updateDeveloper(Long developerId, DeveloperDTO developerDTO);
    public String deleteDeveloper(Long developerId);
    public DeveloperDTO uploadDeveloperImage(Long developerId, MultipartFile file);
}
