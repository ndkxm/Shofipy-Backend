package com.ecommerce.project.service;

import com.ecommerce.project.entity.Category;
import com.ecommerce.project.dto.CategoryDTO;
import com.ecommerce.project.dto.CategoryResponse;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

public interface CategoryService {
    public CategoryResponse getAllCategories(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder);
    public CategoryDTO createCategory(CategoryDTO categoryDTO);
    public String deleteCategory(Long categoryId);
    public CategoryDTO updateCategory(Long categoryId, CategoryDTO categoryDTO);
}
