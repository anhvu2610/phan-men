package com.ptit.example.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class HttpMenuCatalogClientTest {
    @Test
    void getByIdReturnsAuthoritativeMenuItemSnapshot() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        MenuCatalogClient client = new HttpMenuCatalogClient(builder, "http://menu.test");
        server.expect(requestTo("http://menu.test/api/v1/menu-items/7"))
                .andRespond(withSuccess("""
                        {"id":7,"name":"Bun cha","category":"Mon chinh",
                         "description":"Thit nuong","price":75000.00,"available":true}
                        """, MediaType.APPLICATION_JSON));

        assertThat(client.getById(7L).price()).isEqualByComparingTo(new BigDecimal("75000.00"));
        server.verify();
    }

    @Test
    void getByIdMapsMissingItemToBusinessError() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        MenuCatalogClient client = new HttpMenuCatalogClient(builder, "http://menu.test");
        server.expect(requestTo("http://menu.test/api/v1/menu-items/7"))
                .andRespond(withResourceNotFound());

        assertThatThrownBy(() -> client.getById(7L))
                .isInstanceOf(MenuItemUnavailableException.class);
        server.verify();
    }

    @Test
    void getByIdSurfacesCatalogOutageAsServiceUnavailable() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        MenuCatalogClient client = new HttpMenuCatalogClient(builder, "http://menu.test");
        server.expect(requestTo("http://menu.test/api/v1/menu-items/7"))
                .andRespond(withServerError());

        assertThatThrownBy(() -> client.getById(7L))
                .isInstanceOf(CatalogServiceUnavailableException.class);
        server.verify();
    }
}
