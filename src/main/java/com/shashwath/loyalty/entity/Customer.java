package com.shashwath.loyalty.entity;

import com.shashwath.loyalty.exception.InsufficientPointsException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.hibernate.annotations.Check;

/**
 * A customer with the current balance and the lifetime points.
 *
 * <p>The unique constraint is what reliably prevents duplicate emails when two requests arrive at
 * the same moment. The check constraints are the last safety net if the code has a bug: the balance
 * is never negative, and the lifetime points are never lower than the balance.
 */
@Entity
@Table(
        name = "customers",
        uniqueConstraints = @UniqueConstraint(name = "uk_customers_email", columnNames = "email"))
@Check(name = "ck_customers_points_balance", constraints = "points_balance >= 0")
@Check(name = "ck_customers_lifetime_points", constraints = "lifetime_points >= points_balance")
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 255)
    private String email;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    // Stored in addition to the ledger, so that reading it does not need a sum and there is one row
    // to lock. PointsService changes the balance and the ledger in the same transaction.
    @Column(nullable = false)
    private long pointsBalance = 0;

    // All points ever earned. The tier depends on them, so redeeming does not lower them.
    @Column(nullable = false)
    private long lifetimePoints = 0;

    // For JPA only.
    protected Customer() {
    }

    public Customer(String name, String email) {
        this.name = name;
        this.email = email;
    }

    // The column stores microseconds. Cutting the time here keeps the value in memory equal to the
    // one that is read back later.
    @PrePersist
    void setCreatedAt() {
        this.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    // The balance only changes through addPoints and redeemPoints, so there is no setter for it.
    // Math.addExact throws on an overflow, where a plain + would silently become negative.
    public void addPoints(long points) {
        if (points <= 0) {
            throw new IllegalArgumentException("Points to add must be greater than 0");
        }
        // Calculate both before assigning, so that an overflow in the second leaves the first
        // unchanged.
        long newBalance = Math.addExact(this.pointsBalance, points);
        long newLifetimePoints = Math.addExact(this.lifetimePoints, points);
        this.pointsBalance = newBalance;
        this.lifetimePoints = newLifetimePoints;
    }

    // Does not touch the lifetime points. A negative number has to be refused, because subtracting
    // it would add points.
    public void redeemPoints(long points) {
        if (points <= 0) {
            throw new IllegalArgumentException("Points to redeem must be greater than 0");
        }
        if (points > this.pointsBalance) {
            throw new InsufficientPointsException(points, this.pointsBalance);
        }
        this.pointsBalance = this.pointsBalance - points;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public long getPointsBalance() {
        return pointsBalance;
    }

    public long getLifetimePoints() {
        return lifetimePoints;
    }

    // Calculated and not stored, so it can never disagree with the points or the limits in Tier.
    public Tier getTier() {
        return Tier.forLifetimePoints(lifetimePoints);
    }
}
