package com.shashwath.loyalty.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.hibernate.annotations.Check;

/**
 * One entry in the points ledger. Entries never change: a mistake is corrected with a new entry, so
 * there are no setters and every column is {@code updatable = false}.
 *
 * <p>The index contains the id as well, because the history of a customer is read in id order.
 */
@Entity
@Table(
        name = "point_transactions",
        indexes = @Index(
                name = "ix_point_transactions_customer", columnList = "customer_id, id"))
@Check(name = "ck_point_transactions_points", constraints = "points > 0")
public class PointTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(updatable = false)
    private Long id;

    // Lazy, because most callers only need the entry itself.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "customer_id",
            nullable = false,
            updatable = false,
            foreignKey = @ForeignKey(name = "fk_point_transactions_customer"))
    private Customer customer;

    // Stored by name. With ordinals, reordering the enum would change the meaning of existing rows.
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private TransactionType type;

    // Always positive, for REDEEM too. The type gives the direction.
    @Column(nullable = false, updatable = false)
    private long points;

    @Column(nullable = false, updatable = false, length = 255)
    private String description;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    // For JPA only.
    protected PointTransaction() {
    }

    public PointTransaction(
            Customer customer, TransactionType type, long points, String description) {
        this.customer = customer;
        this.type = type;
        this.points = points;
        this.description = description;
    }

    // Cut to microseconds for the same reason as in Customer.
    @PrePersist
    void setCreatedAt() {
        this.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    public Long getId() {
        return id;
    }

    public Customer getCustomer() {
        return customer;
    }

    public TransactionType getType() {
        return type;
    }

    public long getPoints() {
        return points;
    }

    public String getDescription() {
        return description;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
