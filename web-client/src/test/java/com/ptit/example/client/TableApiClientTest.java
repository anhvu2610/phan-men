package com.ptit.example.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class TableApiClientTest {
    @Test
    void listCallsTableServiceAndMapsResponse() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        TableApiClient client = new TableApiClient(builder, "http://tables.test");
        server.expect(requestTo("http://tables.test/api/v1/tables"))
                .andRespond(withSuccess("""
                        [{"id":1,"tableNumber":"A01","seats":2,"status":"AVAILABLE"}]
                        """, MediaType.APPLICATION_JSON));

        assertThat(client.list()).singleElement()
                .extracting(TableView::tableNumber)
                .isEqualTo("A01");
        server.verify();
    }

    @Test
    void updateStatusSendsPatchToTableService() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        TableApiClient client = new TableApiClient(builder, "http://tables.test");
        server.expect(requestTo("http://tables.test/api/v1/tables/1/status"))
                .andExpect(method(HttpMethod.PATCH))
                .andExpect(content().json("{\"status\":\"OCCUPIED\"}"))
                .andRespond(withSuccess("""
                        {"id":1,"tableNumber":"A01","seats":2,"status":"OCCUPIED"}
                        """, MediaType.APPLICATION_JSON));

        assertThat(client.updateStatus(1L, TableStatus.OCCUPIED).status()).isEqualTo("OCCUPIED");
        server.verify();
    }
}
