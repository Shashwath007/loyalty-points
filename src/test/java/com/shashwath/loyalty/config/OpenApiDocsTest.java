package com.shashwath.loyalty.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Checks the generated documentation. WHY we test it: nobody notices wrong documentation until it
 * misleads somebody. If an endpoint is added or changes its status, the first test reminds us.
 *
 * <p>{@code @SpringBootTest} starts the whole app, because springdoc needs to see all controllers.
 * {@code @AutoConfigureMockMvc} adds MockMvc, so that we can send requests without a real server.
 *
 * <p>WHY a database name of its own: this test starts a second copy of the app, next to the one that
 * other tests use. With the same name, both would share one database, and this copy would drop and
 * create the tables that the other one is using.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:openapi-docs-test")
@AutoConfigureMockMvc
class OpenApiDocsTest {

    @Autowired
    private MockMvc mockMvc;

    // Jackson's main class. readTree is like json.loads in Python.
    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void docsHaveOurTitleAndAllOperationsWithTheRightSuccessStatus() throws Exception {
        JsonNode docs = readDocs();

        assertThat(docs.at("/info/title").asText()).isEqualTo("Loyalty Points API");

        // Every status except "default", which the next test checks. We compare the complete maps.
        // WHY: a missing operation, an unexpected one, or an extra status would all be noticed.
        Map<String, String> successStatuses = new TreeMap<>();
        operations(docs).forEach((name, operation) -> {
            StringBuilder statuses = new StringBuilder();
            operation.get("responses").fieldNames().forEachRemaining(status -> {
                if (!status.equals("default")) {
                    statuses.append(status);
                }
            });
            successStatuses.put(name, statuses.toString());
        });

        assertThat(successStatuses).containsExactlyInAnyOrderEntriesOf(Map.of(
                "GET /api/health", "200",
                "GET /api/customers", "200",
                "POST /api/customers", "201",
                "GET /api/customers/{id}", "200",
                "GET /api/customers/{customerId}/points/balance", "200",
                "POST /api/customers/{customerId}/points/earn", "201",
                "POST /api/customers/{customerId}/points/redeem", "201",
                "GET /api/customers/{customerId}/points/transactions", "200"));
    }

    @Test
    void everyOperationDocumentsOurErrorFormat() throws Exception {
        JsonNode docs = readDocs();
        Map<String, JsonNode> operations = operations(docs);

        // WHY this line: with no operations at all, the check below would pass without checking
        // anything.
        assertThat(operations).hasSize(8);
        // at(...) follows a path into the JSON. In this notation, ~1 stands for a slash.
        assertThat(operations).allSatisfy((name, operation) -> assertThat(operation
                .at("/responses/default/content/application~1json/schema/$ref").asText())
                .isEqualTo("#/components/schemas/ApiError"));

        assertThat(docs.at("/components/schemas/ApiError/type").asText()).isEqualTo("object");
        assertThat(docs.at("/components/schemas/ApiError/properties").fieldNames())
                .toIterable()
                .containsExactlyInAnyOrder(
                        "timestamp", "status", "error", "message", "path", "fieldErrors");
    }

    @Test
    void swaggerPageIsAvailable() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }

    private JsonNode readDocs() throws Exception {
        String json = mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json);
    }

    // The JSON is nested: a path contains methods, and each method is one operation. This makes a
    // flat map, with keys such as "GET /api/health".
    private Map<String, JsonNode> operations(JsonNode docs) {
        Map<String, JsonNode> operations = new TreeMap<>();
        docs.get("paths").fields().forEachRemaining(path ->
                path.getValue().fields().forEachRemaining(method -> operations.put(
                        method.getKey().toUpperCase() + " " + path.getKey(), method.getValue())));
        return operations;
    }
}
