package com.iranvilacas.inventory.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProductControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private long createProduct(String name, String sku, int stock) throws Exception {
        String body = """
                {"name": "%s", "sku": "%s", "price": 249.90, "stock": %d}
                """.formatted(name, sku, stock);
        MvcResult result = mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("id").asLong();
    }

    @Test
    void createsProductWithNormalizedSku() throws Exception {
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Teclado mecânico", "sku": "tec-001", "price": 249.90, "stock": 12}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Teclado mecânico"))
                .andExpect(jsonPath("$.sku").value("TEC-001"))
                .andExpect(jsonPath("$.stock").value(12));
    }

    @Test
    void rejectsDuplicateSkuWithConflict() throws Exception {
        createProduct("Teclado mecânico", "TEC-001", 12);

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Outro teclado", "sku": "tec-001", "price": 199.90, "stock": 3}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void movesStockWithValidDelta() throws Exception {
        long id = createProduct("Mouse sem fio", "MOU-001", 10);

        mockMvc.perform(post("/api/products/{id}/stock", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"delta\": -4}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock").value(6));

        mockMvc.perform(post("/api/products/{id}/stock", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"delta\": 10}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock").value(16));
    }

    @Test
    void rejectsStockMovementThatWouldGoNegative() throws Exception {
        long id = createProduct("Monitor 24 polegadas", "MON-001", 2);

        mockMvc.perform(post("/api/products/{id}/stock", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"delta\": -3}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422));

        mockMvc.perform(get("/api/products/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock").value(2));
    }

    @Test
    void searchesByNameAndFiltersLowStock() throws Exception {
        createProduct("Teclado mecânico", "TEC-001", 12);
        createProduct("Teclado simples", "TEC-002", 2);
        createProduct("Mouse sem fio", "MOU-001", 20);

        mockMvc.perform(get("/api/products").param("search", "teclado"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get("/api/products").param("lowStock", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].sku").value("TEC-002"));
    }

    @Test
    void rejectsInvalidProductWithFieldErrors() throws Exception {
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "", "sku": "SKU COM ESPAÇO", "price": -1, "stock": -2}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.name").exists())
                .andExpect(jsonPath("$.fields.sku").exists())
                .andExpect(jsonPath("$.fields.price").exists())
                .andExpect(jsonPath("$.fields.stock").exists());
    }

    @Test
    void healthEndpointReturnsUp() throws Exception {
        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }
}
