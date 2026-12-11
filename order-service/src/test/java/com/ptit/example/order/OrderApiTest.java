package com.ptit.example.order;

import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OrderApiTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private OrderRepository repository;

    @Autowired
    private OrderReviewRepository reviewRepository;

    @MockitoBean
    private MenuCatalogClient menuCatalogClient;

    @BeforeEach
    void setUp() {
        reviewRepository.deleteAll();
        repository.deleteAll();
        reset(menuCatalogClient);
        when(menuCatalogClient.getById(1L)).thenReturn(new MenuItemSnapshot(
                1L, "Pho bo", "Mon chinh", "Nuoc dung", new BigDecimal("69000.00"), true, 12));
        when(menuCatalogClient.getById(2L)).thenReturn(new MenuItemSnapshot(
                2L, "Goi cuon", "Khai vi", "Tom va rau", new BigDecimal("45000.00"), true, 8));
    }

    @Test
    void createStoresPriceSnapshotAndReturnsCreatedOrder() throws Exception {
        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tableId":1,"paymentMethod":"CASH","items":[
                                  {"menuItemId":1,"quantity":2},
                                  {"menuItemId":2,"quantity":1}
                                ]}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tableId").value(1))
                .andExpect(jsonPath("$.totalAmount").value(183000.00))
                .andExpect(jsonPath("$.items[0].itemName").value("Pho bo"))
                .andExpect(jsonPath("$.items[1].itemName").value("Goi cuon"))
                .andExpect(jsonPath("$.estimatedPreparationMinutes").value(32))
                .andExpect(jsonPath("$.paymentStatus").value("PENDING"));
    }

    @Test
    void createRejectsEmptyOrder() throws Exception {
        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tableId\":1,\"paymentMethod\":\"CASH\",\"items\":[]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getUnknownOrderReturnsProblemDetail() throws Exception {
        mockMvc.perform(get("/api/v1/orders/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Order 999 was not found"));
    }

    @Test
    void createRejectsUnavailableMenuItem() throws Exception {
        when(menuCatalogClient.getById(1L)).thenReturn(new MenuItemSnapshot(
                1L, "Pho bo", "Mon chinh", "Nuoc dung", new BigDecimal("69000.00"), false, 12));

        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tableId":1,"paymentMethod":"CASH","items":[{"menuItemId":1,"quantity":1}]}
                                """))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void demoCardPaymentUsesFactoryMethodProcessor() throws Exception {
        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tableId":2,"paymentMethod":"DEMO_CARD","items":[{"menuItemId":1,"quantity":1}]}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.paymentStatus").value("SUCCEEDED"));
    }

    @Test
    void kitchenQueueOrdersTicketsByArrivalAndAddsPreparationTime() throws Exception {
        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tableId":1,"paymentMethod":"CASH","items":[{"menuItemId":1,"quantity":1}]}
                                """))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tableId":2,"paymentMethod":"CASH","items":[{"menuItemId":2,"quantity":1}]}
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/orders/queue"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", org.hamcrest.Matchers.hasSize(2)))
                .andExpect(jsonPath("$[0].queuePosition").value(1))
                .andExpect(jsonPath("$[0].estimatedWaitMinutes").value(12))
                .andExpect(jsonPath("$[1].queuePosition").value(2))
                .andExpect(jsonPath("$[1].estimatedWaitMinutes").value(20));
    }

    @Test
    void orderStatusMustFollowKitchenFlowBeforeReviewCanBeRecorded() throws Exception {
        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tableId":1,"paymentMethod":"CASH","items":[{"menuItemId":1,"quantity":1}]}
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(patch("/api/v1/orders/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"READY\"}"))
                .andExpect(status().isConflict());
        for (String status : new String[] {"PREPARING", "READY", "SERVED"}) {
            mockMvc.perform(patch("/api/v1/orders/1/status")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\":\"" + status + "\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value(status));
        }

        mockMvc.perform(post("/api/v1/orders/1/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerName":"Linh","rating":5,"comment":"Mon ngon"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rating").value(5));
        mockMvc.perform(get("/api/v1/orders/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.review.customerName").value("Linh"));
        mockMvc.perform(post("/api/v1/orders/1/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":4}"))
                .andExpect(status().isConflict());
    }
}
