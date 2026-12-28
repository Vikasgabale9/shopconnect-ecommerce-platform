package com.commerceflow.product.repository;

import com.commerceflow.product.domain.Product;
import com.commerceflow.product.domain.ProductStatus;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, UUID> {

    boolean existsBySku(String sku);

    @Query(
        value = """
            select p from Product p
            join fetch p.category c
            where (:status is null or p.status = :status)
              and (:categoryId is null or c.id = :categoryId)
              and (
                  coalesce(:keyword, '') = ''
                  or lower(p.name) like concat('%', lower(coalesce(:keyword, '')), '%')
                  or lower(p.sku) like concat('%', lower(coalesce(:keyword, '')), '%')
              )
            """,
        countQuery = """
            select count(p) from Product p
            where (:status is null or p.status = :status)
              and (:categoryId is null or p.category.id = :categoryId)
              and (
                  coalesce(:keyword, '') = ''
                  or lower(p.name) like concat('%', lower(coalesce(:keyword, '')), '%')
                  or lower(p.sku) like concat('%', lower(coalesce(:keyword, '')), '%')
              )
            """
    )
    Page<Product> search(
        @Param("status") ProductStatus status,
        @Param("categoryId") UUID categoryId,
        @Param("keyword") String keyword,
        Pageable pageable
    );
}
