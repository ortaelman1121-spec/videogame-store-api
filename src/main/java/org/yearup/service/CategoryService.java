package org.yearup.service;

import org.springframework.stereotype.Service;
import org.yearup.models.Category;
import org.yearup.repository.CategoryRepository;

import java.util.List;

@Service
public class CategoryService
{
    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository)
    {
        this.categoryRepository = categoryRepository;
    }

    public List<Category> getAllCategories()
    {
        // get all categories, retrieve all categories from database
        return categoryRepository.findAll();
    }

    public Category getById(int categoryId)
    {
        // find the category using its ID
        return categoryRepository.findById(categoryId).orElse(null);
    }

    public Category create(Category category)
    {
        // create a new category
        category.setCategoryId(0);
        return categoryRepository.save(category);
    }

    public Category update(int categoryId, Category category)
    {
        // update category and return the updated category
        //find existing category
        Category existing = categoryRepository.findById(categoryId).orElse(null);

        //checking if category exists
        if (existing == null)
        {
            return null;
        }

        //update categories information
        existing.setName(category.getName());
        existing.setDescription(category.getDescription());

        //save and return the updated category
        return categoryRepository.save(existing);
    }

    public void delete(int categoryId)
    {
        // delete category using its id
        categoryRepository.deleteById(categoryId);
    }
}
