package com.example.orders;


import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.orders.orders.OrderRepository;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;



@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OrderControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired OrderRepository repository;

    final String URL = "/api/v1/orders";

    @BeforeEach
    void cleanDb() {
        repository.deleteAll();
    }

    // ---------- helpers ----------

    private JsonNode createOrder(String name, String amount) throws Exception {
        String body = """
                { "customerName": "%s", "amount": %s }
                """.formatted(name, amount);

        String response = mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        return objectMapper.readTree(response);
    }

    private String patchStatus(long id, String status) throws Exception {
        return mockMvc.perform(patch(URL + "/{id}/status", id)
                        .param("status", status))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    // ---------- 1. creare validă ----------

    @Test
    void createOrder_valid_returns201WithPendingStatus() throws Exception {
        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "customerName": "Ion Popescu", "amount": 149.99 }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.customerName").value("Ion Popescu"))
                .andExpect(jsonPath("$.amount").value(149.99))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.updatedAt").isNotEmpty());
    }

    // ---------- 2. creare cu date invalide ----------

    @ParameterizedTest
    @ValueSource(strings = {
            "{ \"customerName\": \"\", \"amount\": 10 }",
            "{ \"customerName\": \"   \", \"amount\": 10 }",
            "{ \"amount\": 10 }",
            "{ \"customerName\": \"Ion\", \"amount\": 0 }",
            "{ \"customerName\": \"Ion\", \"amount\": -5 }",
            "{ \"customerName\": \"Ion\" }",
            "{ \"customerName\": \"Ion\", \"amount\": \"abc\" }",
            "not a json"
    })
    void createOrder_invalidData_returns400(String invalidBody) throws Exception {
        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        assertThat(repository.count()).isZero();
    }

    @Test
    void createOrder_missingBody_returns400() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    // ---------- 3. actualizare corectă de status ----------

    @Test
    void updateStatus_pendingToCompleted_returns200() throws Exception {
        long id = createOrder("Ion", "100").get("id").asLong();
            
        mockMvc.perform(patch(URL + "/{id}/status", id).param("status", "COMPLETED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        mockMvc.perform(get(URL + "/{id}", id))
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    void updateStatus_pendingToCancelled_returns200() throws Exception {
        long id = createOrder("Ion", "100").get("id").asLong();

        mockMvc.perform(patch(URL + "/{id}/status", id).param("status", "CANCELLED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    // ---------- 4. modificare din status final ----------

    @Test
    void updateStatus_fromCompletedToCancelled_returns409() throws Exception {
        long id = createOrder("Ion", "100").get("id").asLong();
        patchStatus(id, "COMPLETED");

        mockMvc.perform(patch(URL + "/{id}/status", id).param("status", "CANCELLED"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // statusul a rămas COMPLETED
        mockMvc.perform(get(URL + "/{id}", id))
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    void updateStatus_fromCancelledToCompleted_returns409() throws Exception {
        long id = createOrder("Ion", "100").get("id").asLong();
        patchStatus(id, "CANCELLED");

        mockMvc.perform(patch(URL + "/{id}/status", id).param("status", "COMPLETED"))
                .andExpect(status().isConflict());
    }

    @Test
    void updateStatus_fromCompletedToPending_returns409() throws Exception {
        long id = createOrder("Ion", "100").get("id").asLong();
        patchStatus(id, "COMPLETED");

        mockMvc.perform(patch(URL + "/{id}/status", id).param("status", "PENDING"))
                .andExpect(status().isConflict());
    }

    // ---------- 5. comandă inexistentă ----------

    @Test
    void getOrder_nonExistent_returns404() throws Exception {
        mockMvc.perform(get(URL + "/{id}", 9999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message", containsString("9999")));
    }

    @Test
    void updateStatus_nonExistentOrder_returns404() throws Exception {
        mockMvc.perform(patch(URL + "/{id}/status", 9999).param("status", "COMPLETED"))
                .andExpect(status().isNotFound());
    }

    // ---------- 6. același status: updatedAt nemodificat ----------

    @Test
    void updateStatus_sameStatus_doesNotChangeUpdatedAt() throws Exception {
        long id = createOrder("Ion", "100").get("id").asLong();
        patchStatus(id, "COMPLETED");

        String before = objectMapper.readTree(
                mockMvc.perform(get(URL + "/{id}", id))
                        .andReturn().getResponse().getContentAsString())
                .get("updatedAt").asText();

        Thread.sleep(50);  

        mockMvc.perform(patch(URL + "/{id}/status", id).param("status", "COMPLETED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.updatedAt").value(before));

        String after = objectMapper.readTree(
                mockMvc.perform(get(URL + "/{id}", id))
                        .andReturn().getResponse().getContentAsString())
                .get("updatedAt").asText();

        assertThat(after).isEqualTo(before);
    }
 
        // ---------- 7. stergere comandă existentă ----------
        @Test
        void deleteOrder_existing_returns204AndOrderIsGone() throws Exception {
                long id = createOrder("Ion", "100").get("id").asLong();

                mockMvc.perform(delete(URL + "/{id}", id))
            .andExpect(status().isNoContent());

                mockMvc.perform(get(URL + "/{id}", id))
            .andExpect(status().isNotFound());  
        }
        @Test
        void deleteOrder_nonExistent_returns404() throws Exception {
        mockMvc.perform(delete(URL + "/{id}", 9999))
            .andExpect(status().isNotFound());
        }
}