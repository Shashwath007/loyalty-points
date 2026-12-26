package com.shashwath.loyalty.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Allows our React app to call this API from a browser. It does the same job as
 * {@code app.add_middleware(CORSMiddleware, ...)} in FastAPI.
 *
 * <p>An origin is the first part of an address: the protocol, the host and the port. If one of them is
 * different, it is a different origin. So http://localhost:5173 (React) and http://localhost:8080 (this
 * API) are two origins, although they run on the same computer.
 *
 * <p>By default, a browser does not let a page read answers from another origin. CORS (Cross-Origin
 * Resource Sharing) is how a server says "this other origin is fine". It does that with response
 * headers, such as Access-Control-Allow-Origin.
 *
 * <p>CORS is a rule that browsers follow. It is not a login and does not protect the API. A program such
 * as curl, or another server, can leave out the Origin header or send a false one, so it is not stopped.
 *
 * <p>"implements" compared to "extends": with "extends", a class inherits finished code from a parent
 * class, as GlobalExceptionHandler does. With "implements", it promises to offer the methods of an
 * interface, a bit like a Protocol in Python. A class can extend only one class, but implement many
 * interfaces. WebMvcConfigurer is an interface with many optional methods for changing Spring's web
 * settings. We override only the one we need, and Spring calls it at startup.
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    private final String[] allowedOrigins;

    // @Value reads a setting from application.properties, like os.environ["..."] in Python.
    // Spring splits the text at the commas, because we ask for an array.
    // If the setting is missing, the app does not start. WHY that is good: we notice at once.
    public CorsConfig(@Value("${app.cors.allowed-origins}") String[] allowedOrigins) {
        this.allowedOrigins = allowedOrigins;
    }

    // Before some requests, the browser first asks for permission with an OPTIONS request. This is
    // called a preflight: "may this origin send a POST with a Content-Type header?". Only if the
    // answer is yes does it send the real request. Spring answers it for us, so no controller
    // method is needed.
    //
    // WHY it does that before a JSON POST: an old-style HTML form can only send a few content
    // types, and JSON is not one of them. Servers written before CORS never expected such a
    // request from another website, so the browser asks first. A simple GET needs no preflight.
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        // Only our API. The Swagger page is on the same origin as the API, so it needs no rule.
        registry.addMapping("/api/**")
                // WHY not "*", which means every origin: then any website that somebody visits
                // could use this API through their browser, even one that runs only on their own
                // computer or in a company network. We name exactly who may do that.
                .allowedOrigins(allowedOrigins)
                // Only what the API really uses. Anything else is refused.
                .allowedMethods("GET", "POST")
                .allowedHeaders("Content-Type")
                // Credentials are cookies and logins. This app has neither, so we do not allow them.
                .allowCredentials(false)
                // The browser may remember the answer to a preflight for one hour (3600 seconds).
                // WHY: otherwise it could send two requests for nearly every POST.
                .maxAge(3600);
    }
}
