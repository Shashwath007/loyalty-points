package com.shashwath.loyalty.repository;

import com.shashwath.loyalty.entity.PointTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Reads and writes ledger entries. */
public interface PointTransactionRepository extends JpaRepository<PointTransaction, Long> {

    // Finds the entries of one customer. In Django this would be filter(customer_id=...).
    //
    // WHY we write the query ourselves: Spring could build it from the name of the method, but
    // that version also joins the customers table. The join is not needed, because every entry
    // already has the customer_id column. With t.customer.id, Hibernate uses that column directly.
    //
    // Pageable is the question: which page, how many entries on it, and in which order. Spring
    // turns it into ORDER BY, OFFSET and LIMIT (some databases use other words for these).
    //
    // Page is the answer: the entries of that page, and how many entries there are in total. To
    // find the total, Spring usually runs a second query, a "select count". It skips that one if
    // it can work out the total itself, for example when all entries fit on the first page.
    // Spring makes the count query from ours, and adds the ORDER BY from the Pageable.
    @Query("select t from PointTransaction t where t.customer.id = :customerId")
    Page<PointTransaction> findByCustomerId(
            @Param("customerId") Long customerId, Pageable pageable);
}
