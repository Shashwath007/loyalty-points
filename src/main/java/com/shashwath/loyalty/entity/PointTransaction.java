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
 * One entry in the points ledger: a customer earned or redeemed some points.
 *
 * <p>WHY nothing can change after saving: a ledger is like a bank statement. If an entry could be
 * edited, nobody could trust the history any more. A mistake is fixed by adding a new entry, never
 * by editing an old one. So there are no setters, and every column has {@code updatable = false},
 * which tells Hibernate never to put it in an UPDATE.
 *
 * <p>{@code @Check} adds a rule to the table, like {@code CheckConstraint("points > 0")} in
 * SQLAlchemy. The database then refuses any row that breaks it. It comes from Hibernate, because
 * this version of the JPA standard has no annotation for it.
 *
 * <p>{@code @Index} adds a database index, like {@code Index(...)} in SQLAlchemy. An index is a sorted
 * list that the database keeps next to the table, like the index at the back of a book. WHY we need
 * it: without one, the database may have to read every customer's entries to find one customer's.
 *
 * <p>WHY the index has the id as well: we show the history sorted by id. In this index, the entries of
 * one customer are already in that order, so the database does not have to sort them again.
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

    // @ManyToOne: many ledger entries belong to one customer. It is like
    // ForeignKey(Customer) in Django, or relationship() with a ForeignKey in SQLAlchemy.
    //
    // A foreign key is a column that holds the id of a row in another table. The database makes
    // sure that the customer really exists, so an entry can never point to nobody.
    // @JoinColumn sets the name of that column and of the foreign key rule.
    //
    // LAZY means: do not load the customer until we use it. WHY: often we need only the entry,
    // and loading the customer as well would be wasted work. Django and SQLAlchemy also do this
    // by default, but JPA does not for @ManyToOne, so we ask for it.
    // It only works while the database session is open, which means inside the service layer.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "customer_id",
            nullable = false,
            updatable = false,
            foreignKey = @ForeignKey(name = "fk_point_transactions_customer"))
    private Customer customer;

    // @Enumerated says how to store the enum. STRING stores the name, such as "EARN".
    // WHY not the position number (0, 1), which is the default: if someone later adds a value at
    // the start of the list or changes the order, every old row would silently get a new meaning.
    // Names are also easier to read when we look at the table.
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private TransactionType type;

    // Always a positive number, for REDEEM too. The type says whether the points were added or
    // taken away. WHY: with a minus sign as well, "REDEEM -50" could be understood in two ways.
    @Column(nullable = false, updatable = false)
    private long points;

    @Column(nullable = false, updatable = false, length = 255)
    private String description;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    // For JPA only, as in Customer.
    protected PointTransaction() {
    }

    public PointTransaction(
            Customer customer, TransactionType type, long points, String description) {
        this.customer = customer;
        this.type = type;
        this.points = points;
        this.description = description;
    }

    // Cut to microseconds, as in Customer, so that the time is the same when it is read back.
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
