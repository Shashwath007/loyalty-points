package com.shashwath.loyalty.repository;

import com.shashwath.loyalty.entity.Customer;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Reads and writes customers in the database, like {@code Customer.objects} in Django.
 *
 * <p>An interface only lists methods, without any code in them. We never write a class for this
 * one: Spring Data creates the implementation when the app starts.
 *
 * <p>Extending {@code JpaRepository<Customer, Long>} gives us save, findById, findAll, delete and
 * more for free. The two types in the brackets are the entity and the type of its id.
 */
public interface CustomerRepository extends JpaRepository<Customer, Long> {

    // Spring reads the method name and builds the query from it:
    //   existsBy -> answer true or false: is there at least one matching row?
    //   Email    -> compare the "email" field with the value passed in
    // The SQL is roughly: select id from customers where email = ? (stopping at the first match)
    // If the name used a field that Customer does not have, the app would fail at startup.
    boolean existsByEmail(String email);

    // Loads a customer and locks the row. Use this before changing the balance.
    //
    // The problem it prevents is called a "lost update". The balance is 100, and two requests
    // that each add 50 arrive at the same moment:
    //   request A reads 100
    //   request B reads 100
    //   request A saves 150
    //   request B saves 150      <- should be 200, so 50 points are lost
    //
    // A row lock makes the requests take turns. The first one locks the row, and the second one
    // has to wait at this line until the first transaction has ended. It then reads the new
    // balance, 150, and correctly saves 200. Other customers are other rows, so they never wait.
    //
    // @Lock with PESSIMISTIC_WRITE adds "for update" to the SQL, like select_for_update() in
    // Django or with_for_update() in SQLAlchemy. It only works inside a transaction.
    //
    // @Query gives the query ourselves, because we want our own method name. It is written in
    // JPQL, which looks like SQL but uses our Java names: "Customer" is the class and "c.id" is
    // its field. Hibernate translates it into the SQL of the database we use.
    // @Param connects the method parameter to :id in the query.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Customer c where c.id = :id")
    Optional<Customer> findByIdForUpdate(@Param("id") Long id);
}
