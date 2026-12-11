package com.ptit.example.menu;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MenuItemApiTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MenuItemRepository repository;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
        repository.save(new MenuItem("Pho bo", "Mon chinh", "Nuoc dung ham xuong",
                new BigDecimal("69000.00"), true, 12));
        repository.save(new MenuItem("Mon tam dung", "Mon chinh", "Khong con phuc vu",
                new BigDecimal("50000.00"), false, 10));
    }

    @Test
    void listShowsOnlyAvailableMenuItems() throws Exception {
        mockMvc.perform(get("/api/v1/menu-items"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Pho bo"))
                .andExpect(jsonPath("$[0].preparationMinutes").value(12));
    }

    @Test
    void getByIdReturnsProblemWhenItemDoesNotExist() throws Exception {
        mockMvc.perform(get("/api/v1/menu-items/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Menu item 999 was not found"));
    }
}
