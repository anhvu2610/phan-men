package com.ptit.example.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class OrderApiClientTest {
    @Test
    void createSubmitsOrderAndMapsConfirmation() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        OrderApiClient client = new OrderApiClient(builder, "http://orders.test");
        server.expect(requestTo("http://orders.test/api/v1/orders"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("""
                        {"id":42,"tableId":1,"status":"CREATED","paymentMethod":"CASH",
                         "paymentStatus":"PENDING","totalAmount":69000.00,
                         "createdAt":"2026-11-29T12:00:00Z","items":[],
                         "estimatedPreparationMinutes":12,"queuePosition":1,"estimatedWaitMinutes":12,
                         "estimatedReadyAt":"2026-11-29T12:12:00Z","review":null}
                        """, MediaType.APPLICATION_JSON));

        OrderApiClient.OrderView result = client.create(new OrderApiClient.CreateOrderCommand(
                1L, PaymentMethod.CASH, List.of(new OrderApiClient.ItemCommand(1L, 1))));

        assertThat(result.id()).isEqualTo(42L);
        assertThat(result.totalAmount()).isEqualByComparingTo(new BigDecimal("69000.00"));
        server.verify();
    }
}
