
package com.commerceflow.product.service;

import com.commerceflow.product.domain.Category;
import com.commerceflow.product.dto.ProductRequest;
import com.commerceflow.product.exception.ConflictException;
import com.commerceflow.product.repository.CategoryRepository;
import com.commerceflow.product.repository.ProductRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ProductServiceTest {

    private ProductRepository products;
    private CategoryRepository categories;
    private ProductService service;
    private UUID categoryId;

    @BeforeEach
    void setUp() {
        products = mock(ProductRepository.class);
        categories = mock(CategoryRepository.class);
        service = new ProductService(products, categories);
        categoryId = UUID.randomUUID();
    }

    @Test
    void createNormalizesSkuAndPersistsProductWithImageUrl() {
        Category category = new Category("Books", "books", "Books");

        when(products.existsBySku("SKU-100")).thenReturn(false);
        when(categories.findById(categoryId)).thenReturn(Optional.of(category));
        when(products.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        service.create(new ProductRequest(
                " sku-100 ",
                "Notebook",
                "Plain",
                new BigDecimal("12.50"),
                categoryId,
                "https://example.com/notebook.jpg"
        ));

        verify(products).save(argThat(product ->
                product.getSku().equals("SKU-100")
                && product.getName().equals("Notebook")
                && product.getPrice().compareTo(new BigDecimal("12.50")) == 0
                && product.getImageUrl().equals("https://example.com/notebook.jpg")
        ));
    }

    @Test
    void createAllowsNullImageUrl() {
        Category category = new Category("Books", "books", "Books");

        when(products.existsBySku("SKU-101")).thenReturn(false);
        when(categories.findById(categoryId)).thenReturn(Optional.of(category));
        when(products.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        service.create(new ProductRequest(
                "SKU-101",
                "Pen",
                "Blue ink",
                new BigDecimal("10.00"),
                categoryId,
                null
        ));

        verify(products).save(argThat(product ->
                product.getImageUrl() == null
        ));
    }

    @Test
    void createRejectsDuplicateSkuBeforeSaving() {
        when(products.existsBySku("SKU-100")).thenReturn(true);

        assertThrows(ConflictException.class, () ->
                service.create(new ProductRequest(
                        "sku-100",
                        "Notebook",
                        null,
                        new BigDecimal("12.50"),
                        categoryId,
                        null
                ))
        );

        verify(products, never()).save(any());
    }

    @Test
    void createRejectsInactiveCategory() {
        Category category = new Category("Archived", "archived", "Inactive");
        category.update("Archived", "archived", "Inactive", false);

        when(products.existsBySku("SKU-100")).thenReturn(false);
        when(categories.findById(categoryId)).thenReturn(Optional.of(category));

        assertThrows(ConflictException.class, () ->
                service.create(new ProductRequest(
                        "sku-100",
                        "Notebook",
                        null,
                        new BigDecimal("12.50"),
                        categoryId,
                        null
                ))
        );

        verify(products, never()).save(any());
    }
}
