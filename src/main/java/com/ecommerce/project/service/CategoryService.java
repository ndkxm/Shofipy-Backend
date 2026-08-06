package com.ecommerce.project.service;

import com.ecommerce.project.entity.Category;
import com.ecommerce.project.dto.CategoryDTO;
import com.ecommerce.project.dto.CategoryResponse;
import org.springframework.web.multipart.MultipartFile;

public interface CategoryService {
    public CategoryResponse getAllCategories(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder);
    public CategoryDTO createCategory(CategoryDTO categoryDTO);
    public String deleteCategory(Long categoryId);
    public CategoryDTO updateCategory(Long categoryId, CategoryDTO categoryDTO);
    public CategoryDTO uploadCategoryImage(Long categoryId, MultipartFile file);
}
