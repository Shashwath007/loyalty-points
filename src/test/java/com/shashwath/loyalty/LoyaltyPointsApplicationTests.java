package com.shashwath.loyalty;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Checks that the whole app can start.
 *
 * <p>{@code @SpringBootTest} builds the full app the way it is built in real life, with every class
 * and setting. By default it uses a pretend web server, so no real port is opened.
 *
 * <p>WHY it is useful: a wrong setting or a missing class often shows up only at startup. This test
 * catches that before we run the app ourselves.
 */
@SpringBootTest
class LoyaltyPointsApplicationTests {

    // @Test marks a method as a test. JUnit looks for this annotation,
    // while pytest looks for names that start with test_.
    //
    // The body is empty on purpose. Spring starts the app before this method runs,
    // so if the app cannot start, the test fails.
    @Test
    void contextLoads() {
    }
}
