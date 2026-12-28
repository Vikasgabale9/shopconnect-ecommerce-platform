
package com.commerceflow.product.service;

import com.commerceflow.product.domain.*;
import com.commerceflow.product.dto.*;
import com.commerceflow.product.exception.*;
import com.commerceflow.product.repository.*;

import java.util.UUID;

import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ProductService {

    private final ProductRepository products;
    private final CategoryRepository categories;

    public ProductService(ProductRepository products, CategoryRepository categories) {
        this.products = products;
        this.categories = categories;
    }

    public ProductResponse create(ProductRequest request) {
        String sku = request.sku().trim().toUpperCase();

        if (products.existsBySku(sku)) {
            throw new ConflictException("SKU already exists");
        }

        Category category = activeCategory(request.categoryId());

        Product product = new Product(
                sku,
                request.name().trim(),
                request.description(),
                request.price(),
                category,
                request.imageUrl()
        );

        return ProductResponse.from(products.save(product));
    }

    @Transactional(readOnly = true)
    public ProductResponse get(UUID id) {
        Product product = products.findById(id)
                .orElseThrow(() -> new NotFoundException("Product not found"));

        return ProductResponse.from(product);
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> search(
            String keyword,
            UUID categoryId,
            ProductStatus status,
            Pageable pageable
    ) {
        return products.search(
                status,
                categoryId,
                keyword == null || keyword.isBlank() ? null : keyword.trim(),
                pageable
        ).map(ProductResponse::from);
    }

    public ProductResponse update(UUID id, ProductUpdateRequest request) {
        Product product = products.findById(id)
                .orElseThrow(() -> new NotFoundException("Product not found"));

        product.update(
                request.name().trim(),
                request.description(),
                request.price(),
                activeCategory(request.categoryId()),
                request.status(),
                request.imageUrl()
        );

        return ProductResponse.from(product);
    }

    public ProductResponse changeStatus(UUID id, ProductStatus status) {
        Product product = products.findById(id)
                .orElseThrow(() -> new NotFoundException("Product not found"));

        product.setStatus(status);

        return ProductResponse.from(product);
    }

    public ProductResponse archive(UUID id) {
        return changeStatus(id, ProductStatus.ARCHIVED);
    }

    private Category activeCategory(UUID id) {
        Category category = categories.findById(id)
                .orElseThrow(() -> new NotFoundException("Category not found"));

        if (!category.isActive()) {
            throw new ConflictException("Cannot assign an inactive category");
        }

        return category;
    }
}
