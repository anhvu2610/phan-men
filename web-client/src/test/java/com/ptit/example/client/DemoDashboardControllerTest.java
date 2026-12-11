package com.ptit.example.client;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("demo")
class DemoDashboardControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void demoDashboardShowsExplicitDemoLabelAndRestaurantData() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("dashboard"))
                .andExpect(content().string(containsString("Chế độ xem trước")))
                .andExpect(content().string(containsString("Phở bò")));
    }

    @Test
    void demoOrderCreationReturnsConfirmation() throws Exception {
        mockMvc.perform(post("/orders")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("tableId", "1")
                        .param("items[0].menuItemId", "1")
                        .param("items[0].selected", "true")
                        .param("items[0].quantity", "2")
                        .param("items[1].menuItemId", "2")
                        .param("items[1].selected", "true")
                        .param("items[1].quantity", "1")
                        .param("paymentMethod", "CASH"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/?created=9001"));

        mockMvc.perform(get("/").param("created", "9001"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Đơn đã được tạo")));
    }

    @Test
    void demoTableStatusCanBeChanged() throws Exception {
        mockMvc.perform(post("/tables/1/status").param("status", "OCCUPIED"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));
    }
}
