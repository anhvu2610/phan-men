package com.ptit.example.client;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.ResourceAccessException;

@WebMvcTest(DashboardController.class)
class DashboardControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MenuApiClient menuApiClient;

    @MockitoBean
    private TableApiClient tableApiClient;

    @MockitoBean
    private OrderApiClient orderApiClient;

    @BeforeEach
    void setUp() {
        when(menuApiClient.listAvailable()).thenReturn(List.of(new MenuItemView(
                1L, "Pho bo", "Mon chinh", "Nuoc dung", new BigDecimal("69000.00"), true, 12)));
        when(tableApiClient.list()).thenReturn(List.of(new TableView(1L, "A01", 2, "AVAILABLE")));
        when(orderApiClient.getKitchenQueue()).thenReturn(List.of());
    }

    @Test
    void dashboardShowsMenuAndTables() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("dashboard"))
                .andExpect(content().string(containsString("Pho bo")))
                .andExpect(content().string(containsString("A01")));
    }

    @Test
    void validOrderFormRedirectsToCreatedOrder() throws Exception {
        when(orderApiClient.create(any())).thenReturn(new OrderApiClient.OrderView(
                42L, 1L, "CREATED", "CASH", "PENDING", new BigDecimal("69000.00"),
                OffsetDateTime.now(), List.of(), 12, 1, 12, OffsetDateTime.now().plusMinutes(12), null));

        mockMvc.perform(post("/orders")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("tableId", "1")
                        .param("items[0].menuItemId", "1")
                        .param("items[0].selected", "true")
                        .param("items[0].quantity", "1")
                        .param("items[1].menuItemId", "2")
                        .param("items[1].selected", "true")
                        .param("items[1].quantity", "2")
                        .param("paymentMethod", "CASH"))
                .andExpect(status().is3xxRedirection())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl("/orders/42"));

        ArgumentCaptor<OrderApiClient.CreateOrderCommand> command =
                ArgumentCaptor.forClass(OrderApiClient.CreateOrderCommand.class);
        verify(orderApiClient).create(command.capture());
        org.assertj.core.api.Assertions.assertThat(command.getValue().items()).containsExactly(
                new OrderApiClient.ItemCommand(1L, 1),
                new OrderApiClient.ItemCommand(2L, 2));
    }

    @Test
    void orderDetailsAndInvoiceRenderTheFullOrder() throws Exception {
        OffsetDateTime createdAt = OffsetDateTime.now();
        when(orderApiClient.getById(42L)).thenReturn(new OrderApiClient.OrderView(
                42L,
                1L,
                "SERVED",
                "CASH",
                "PENDING",
                new BigDecimal("69000.00"),
                createdAt,
                List.of(new OrderApiClient.OrderItemView(
                        1L, "Pho bo", new BigDecimal("69000.00"), 1, 12, new BigDecimal("69000.00"))),
                12,
                0,
                0,
                null,
                null));

        mockMvc.perform(get("/orders/42"))
                .andExpect(status().isOk())
                .andExpect(view().name("order-detail"))
                .andExpect(content().string(containsString("Pho bo")))
                .andExpect(content().string(containsString("69,000 đ")))
                .andExpect(content().string(containsString("Đánh giá sau bữa ăn")));

        mockMvc.perform(get("/orders/42/invoice"))
                .andExpect(status().isOk())
                .andExpect(view().name("invoice"))
                .andExpect(content().string(containsString("In hóa đơn")))
                .andExpect(content().string(containsString("Pho bo")))
                .andExpect(content().string(containsString("69,000 đ")));
    }

    @Test
    void tableStatusFormCallsTableService() throws Exception {
        when(tableApiClient.updateStatus(1L, TableStatus.OCCUPIED))
                .thenReturn(new TableView(1L, "A01", 2, "OCCUPIED"));

        mockMvc.perform(post("/tables/1/status").param("status", "OCCUPIED"))
                .andExpect(status().is3xxRedirection())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl("/"));
    }

    @Test
    void serviceFailureShowsRetryPage() throws Exception {
        when(menuApiClient.listAvailable()).thenThrow(new ResourceAccessException("connection refused"));

        mockMvc.perform(get("/"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(view().name("service-unavailable"))
                .andExpect(content().string(containsString("Hãy thử lại sau")));
    }
}
