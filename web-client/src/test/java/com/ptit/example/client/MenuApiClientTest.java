package com.ptit.example.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class MenuApiClientTest {
    @Test
    void listAvailableCallsMenuServiceAndMapsResponse() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        MenuApiClient client = new MenuApiClient(builder, "http://menu.test");
        server.expect(requestTo("http://menu.test/api/v1/menu-items"))
                .andRespond(withSuccess("""
                        [{"id":1,"name":"Pho bo","category":"Mon chinh","description":"Nuoc dung",
                          "price":69000.00,"available":true,"preparationMinutes":12}]
                        """, MediaType.APPLICATION_JSON));

        assertThat(client.listAvailable()).singleElement()
                .extracting(MenuItemView::name)
                .isEqualTo("Pho bo");
        server.verify();
    }
}
