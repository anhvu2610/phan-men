package com.ptit.example.client;

import java.util.List;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class MenuApiClient {
    private final RestClient restClient;

    public MenuApiClient(
            RestClient.Builder builder,
            @Value("${services.menu.base-url}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    public List<MenuItemView> listAvailable() {
        List<MenuItemView> items = restClient.get()
                .uri("/api/v1/menu-items")
                .retrieve()
                .body(new ParameterizedTypeReference<>() {
                });
        return Objects.requireNonNull(items, "Menu service returned an empty response body");
    }
}
