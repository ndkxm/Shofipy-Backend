package com.ecommerce.project.service;

import com.ecommerce.project.model.Category;
import com.ecommerce.project.payload.CategoryDTO;
import com.ecommerce.project.payload.CategoryResponse;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

public interface CategoryService {
    public CategoryResponse getAllCategories(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder);
    public CategoryDTO createCategory(CategoryDTO categoryDTO);
    public String deleteCategory(Long categoryId);
    public CategoryDTO updateCategory(Long categoryId, CategoryDTO categoryDTO);
    public List<CategoryDTO> importCategoriesFromExcel(MultipartFile file);
}
