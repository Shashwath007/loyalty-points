package com.shashwath.loyalty.repository;

import com.shashwath.loyalty.entity.PointTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PointTransactionRepository extends JpaRepository<PointTransaction, Long> {

    // A derived query would join the customers table, although customer_id is already in this one.
    @Query("select t from PointTransaction t where t.customer.id = :customerId")
    Page<PointTransaction> findByCustomerId(
            @Param("customerId") Long customerId, Pageable pageable);
}
