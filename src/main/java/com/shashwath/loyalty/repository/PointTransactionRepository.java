package com.shashwath.loyalty.repository;

import com.shashwath.loyalty.entity.PointTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Reads and writes ledger entries.
 *
 * <p>It has no methods of its own yet, because the ones from JpaRepository are enough for now.
 */
public interface PointTransactionRepository extends JpaRepository<PointTransaction, Long> {
}
