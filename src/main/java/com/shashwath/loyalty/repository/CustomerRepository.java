package com.shashwath.loyalty.repository;

import com.shashwath.loyalty.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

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
}
