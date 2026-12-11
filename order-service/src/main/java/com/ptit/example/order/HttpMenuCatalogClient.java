package com.ptit.example.order;

import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClient;

@Component
public class HttpMenuCatalogClient implements MenuCatalogClient {
    private final RestClient restClient;

    public HttpMenuCatalogClient(
            RestClient.Builder builder,
            @Value("${services.menu.base-url}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    @Override
    public MenuItemSnapshot getById(Long id) {
        try {
            MenuItemSnapshot item = restClient.get()
                    .uri("/api/v1/menu-items/{id}", id)
                    .retrieve()
                    .body(MenuItemSnapshot.class);
            return Objects.requireNonNull(item, "Menu service returned an empty item response");
        } catch (HttpClientErrorException.NotFound exception) {
            throw new MenuItemUnavailableException(id);
        } catch (RestClientException exception) {
            throw new CatalogServiceUnavailableException(exception);
        }
    }
}
