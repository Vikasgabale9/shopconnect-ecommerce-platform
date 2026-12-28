package com.commerceflow.order.repository;

import com.commerceflow.order.domain.*;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<CustomerOrder, UUID> {
    @Query(value = "select distinct o from CustomerOrder o left join fetch o.items where (:status is null or o.status = :status)",
           countQuery = "select count(o) from CustomerOrder o where (:status is null or o.status = :status)")
    Page<CustomerOrder> findByStatusWithItems(@Param("status") OrderStatus status, Pageable pageable);

    @Query(value = "select distinct o from CustomerOrder o left join fetch o.items where o.customerId = :customerId and (:status is null or o.status = :status)",
           countQuery = "select count(o) from CustomerOrder o where o.customerId = :customerId and (:status is null or o.status = :status)")
    Page<CustomerOrder> findByCustomerIdAndStatusWithItems(@Param("customerId") UUID customerId,
            @Param("status") OrderStatus status, Pageable pageable);

    @Query("select o from CustomerOrder o left join fetch o.items where o.id = :id")
    java.util.Optional<CustomerOrder> findDetailedById(@Param("id") UUID id);
}
