package com.commerceflow.product.service;

import com.commerceflow.product.domain.Category;
import com.commerceflow.product.dto.*;
import com.commerceflow.product.exception.*;
import com.commerceflow.product.repository.CategoryRepository;
import java.text.Normalizer;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CategoryService {
    private final CategoryRepository repository;
    public CategoryService(CategoryRepository repository) { this.repository = repository; }

    public CategoryResponse create(CategoryRequest request) {
        String slug = slugify(request.name());
        if (repository.existsBySlug(slug)) throw new ConflictException("Category slug already exists");
        Category c = new Category(request.name().trim(), slug, request.description());
        return CategoryResponse.from(repository.save(c));
    }
    @Transactional(readOnly = true)
    public java.util.List<CategoryResponse> list() {
        return repository.findAll().stream().map(CategoryResponse::from).toList();
    }
    @Transactional(readOnly = true)
    public CategoryResponse get(UUID id) {
        return CategoryResponse.from(repository.findById(id).orElseThrow(() -> new NotFoundException("Category not found")));
    }
    public CategoryResponse update(UUID id, CategoryRequest request) {
        Category c = repository.findById(id).orElseThrow(() -> new NotFoundException("Category not found"));
        String slug = slugify(request.name());
        if (repository.existsBySlugAndIdNot(slug, id)) throw new ConflictException("Category slug already exists");
        c.update(request.name().trim(), slug, request.description(), request.active() == null || request.active());
        return CategoryResponse.from(c);
    }
    private String slugify(String input) {
        String normalized = Normalizer.normalize(input.trim().toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        String slug = normalized.replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        if (slug.isBlank()) throw new IllegalArgumentException("Category name must contain letters or numbers");
        return slug;
    }
}
