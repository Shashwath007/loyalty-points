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
 * Compares the generated documentation with the expected endpoints and status codes.
 *
 * <p>It has its own database name, because this second application context would otherwise drop the
 * tables that other tests are using.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:openapi-docs-test")
@AutoConfigureMockMvc
class OpenApiDocsTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void docsHaveOurTitleAndAllOperationsWithTheRightSuccessStatus() throws Exception {
        JsonNode docs = readDocs();

        assertThat(docs.at("/info/title").asText()).isEqualTo("Loyalty Points API");

        // Compare the complete maps, so that a missing, unexpected or changed operation is noticed.
        // The next test checks "default".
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

        // The check below would also pass for an empty map.
        assertThat(operations).hasSize(8);
        // In a JSON pointer, ~1 stands for a slash.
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

    // Flattens the paths into keys such as "GET /api/health".
    private Map<String, JsonNode> operations(JsonNode docs) {
        Map<String, JsonNode> operations = new TreeMap<>();
        docs.get("paths").fields().forEachRemaining(path ->
                path.getValue().fields().forEachRemaining(method -> operations.put(
                        method.getKey().toUpperCase() + " " + path.getKey(), method.getValue())));
        return operations;
    }
}
