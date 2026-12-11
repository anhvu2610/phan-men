package com.ptit.example.table;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DiningTableApiTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DiningTableRepository repository;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
        repository.save(new DiningTable("A01", 2, TableStatus.AVAILABLE));
    }

    @Test
    void listReturnsRestaurantTables() throws Exception {
        mockMvc.perform(get("/api/v1/tables"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].tableNumber").value("A01"));
    }

    @Test
    void updateStatusChangesTableState() throws Exception {
        DiningTable table = repository.findAll().get(0);

        mockMvc.perform(patch("/api/v1/tables/{id}/status", table.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"OCCUPIED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OCCUPIED"));
    }

    @Test
    void updateStatusRejectsMissingStatus() throws Exception {
        DiningTable table = repository.findAll().get(0);

        mockMvc.perform(patch("/api/v1/tables/{id}/status", table.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }
}
