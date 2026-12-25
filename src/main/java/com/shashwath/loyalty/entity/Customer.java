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
 * One customer. Each object of this class matches one row in the "customers" table.
 *
 * <p>{@code @Entity} tells JPA to store this class in the database, like a Django model or a
 * SQLAlchemy mapped class.
 *
 * <p>{@code @Table} sets the table name, like {@code __tablename__} in SQLAlchemy. It also holds the
 * unique constraint. WHY we name the constraint: the name appears in error messages, and
 * "uk_customers_email" is much clearer than a random generated name. WHY the database checks it:
 * two requests could arrive at the same moment, and only the database can reliably stop both from
 * saving the same email.
 *
 * <p>WHY a normal class and not a record: a record can never change after it is created. JPA has to
 * create an empty object first and then fill in the fields, and it sets the id only after the row
 * is saved. A record allows neither.
 *
 * <p>{@code @Check} adds a rule that the database itself enforces: the balance can never go below
 * zero. WHY we want it: our Java code will check this too, but if that code ever has a bug, the
 * database is the last safety net and refuses the change.
 */
@Entity
@Table(
        name = "customers",
        uniqueConstraints = @UniqueConstraint(name = "uk_customers_email", columnNames = "email"))
@Check(name = "ck_customers_points_balance", constraints = "points_balance >= 0")
public class Customer {

    // @Id marks the primary key.
    // @GeneratedValue with IDENTITY means the database picks the next number when a row is
    // inserted, like an auto-increment column.
    // WHY Long and not long: Long can be null, which means "not saved yet".
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // @Column describes the column, like Column(String(100), nullable=False) in SQLAlchemy.
    // The column takes its name from the field.
    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 255)
    private String email;

    // Instant is an exact moment in time, with no time zone confusion.
    // updatable = false: Hibernate never includes this column in an UPDATE, because the moment
    // a customer was created cannot change. The column name becomes created_at.
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    // How many points the customer has right now. Every new customer starts at 0.
    //
    // WHY we keep this as well as the ledger (PointTransaction), which could be added up instead:
    // - Reading one number is fast, no matter how long the history is.
    // - When points are redeemed, there is one row to lock, so two requests at the same moment
    //   cannot spend the same points.
    // The two must always agree, so PointsService changes both in the same transaction.
    @Column(nullable = false)
    private long pointsBalance = 0;

    // WHY JPA needs this: when it reads a row, it first creates an empty object with this
    // constructor and then fills in the fields.
    // WHY protected: our own code should not create a customer without a name and an email.
    protected Customer() {
    }

    // The constructor our own code uses. There is no id or createdAt here, because
    // those are set automatically.
    public Customer(String name, String email) {
        this.name = name;
        this.email = email;
    }

    // @PrePersist makes JPA call this method just before the first save, similar to
    // auto_now_add=True in Django. WHY: nobody can forget to set the time.
    //
    // WHY truncatedTo(MICROS): Java can measure time more finely than the database column stores,
    // which is 6 decimal places (microseconds). Without this, a customer could show one time when
    // created and a slightly different one when read back. Cutting the extra digits off first
    // means both are always the same.
    @PrePersist
    void setCreatedAt() {
        this.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    // The only way to increase the balance.
    //
    // WHY the rule lives here and not only in the service: the entity protects its own data. No
    // matter which code calls this method, the balance can never be changed in a wrong way. That
    // is also why there is no setPointsBalance, which would let anyone write any number.
    //
    // WHY Math.addExact and not a plain +: a Java long has a largest possible value. Going past
    // it does not cause an error. The number silently wraps around and becomes negative. addExact
    // throws an exception instead. Python does not have this problem, because its integers can
    // grow as large as needed.
    public void addPoints(long points) {
        if (points <= 0) {
            throw new IllegalArgumentException("Points to add must be greater than 0");
        }
        this.pointsBalance = Math.addExact(this.pointsBalance, points);
    }

    // The only way to lower the balance.
    //
    // Both checks come before the subtraction, so if one of them throws, nothing has changed.
    // Redeeming exactly the whole balance is allowed and leaves 0.
    //
    // WHY we refuse a negative number: subtracting -50 would add 50 points.
    // WHY a plain minus is safe here: points is never larger than the balance, so the result is
    // always between 0 and the old balance and cannot wrap around.
    public void redeemPoints(long points) {
        if (points <= 0) {
            throw new IllegalArgumentException("Points to redeem must be greater than 0");
        }
        if (points > this.pointsBalance) {
            throw new InsufficientPointsException(points, this.pointsBalance);
        }
        this.pointsBalance = this.pointsBalance - points;
    }

    // Getters let other classes read the private fields. Python code usually reads attributes
    // directly, but in Java it is normal to keep fields private.
    // There are no setters. The name and email never change yet, and the balance only changes
    // through addPoints and redeemPoints.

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
}
