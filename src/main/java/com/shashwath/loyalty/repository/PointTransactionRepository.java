package com.shashwath.loyalty.repository;

import com.shashwath.loyalty.entity.PointTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/** Reads and writes ledger entries. */
public interface PointTransactionRepository extends JpaRepository<PointTransaction, Long> {

    // Spring builds the query from the name of the method: "CustomerId" means the id of the
    // customer. In Django this would be filter(customer_id=...).
    //
    // Pageable is the question: which page, how many entries on it, and in which order. Spring
    // turns it into ORDER BY, OFFSET and LIMIT (some databases use other words for these).
    //
    // Page is the answer: the entries of that page, and how many entries there are in total. To
    // find the total, Spring usually runs a second query, a "select count". It skips that one if
    // it can work out the total itself, for example when all entries fit on the first page.
    Page<PointTransaction> findByCustomerId(Long customerId, Pageable pageable);
}
