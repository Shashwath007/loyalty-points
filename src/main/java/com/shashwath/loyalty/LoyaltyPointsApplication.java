// A package is like a Python package: a folder path that groups code.
// Unlike in Python, the folder path must match the package name.
package com.shashwath.loyalty;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * The starting point of the app.
 *
 * <p>An annotation (a name starting with @) attaches information to a class or method. It looks
 * like a Python decorator, but it does not wrap or run anything by itself. Spring reads the
 * annotations at startup and acts on them.
 *
 * <p>{@code @SpringBootApplication} tells Spring to do two main things:
 * <ul>
 *   <li>Scan this package and the packages below it for our classes, such as controllers.
 *       WHY this class sits in the top package: anything outside it would not be found.</li>
 *   <li>Set up sensible defaults based on the libraries it finds. We have the web starter, so
 *       it starts a Tomcat web server for us.</li>
 * </ul>
 */
@SpringBootApplication
public class LoyaltyPointsApplication {

    // Java starts a program by calling main, like the code under
    // if __name__ == "__main__": in Python.
    // This one line is similar to uvicorn.run(app) in a FastAPI project.
    public static void main(String[] args) {
        SpringApplication.run(LoyaltyPointsApplication.class, args);
    }
}
