package com.ptit.example.client;

import java.util.List;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class TableApiClient {
    private final RestClient restClient;

    public TableApiClient(
            RestClient.Builder builder,
            @Value("${services.tables.base-url}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    public List<TableView> list() {
        List<TableView> tables = restClient.get()
                .uri("/api/v1/tables")
                .retrieve()
                .body(new ParameterizedTypeReference<>() {
                });
        return Objects.requireNonNull(tables, "Table service returned an empty response body");
    }

    public TableView updateStatus(Long id, TableStatus status) {
        TableView table = restClient.patch()
                .uri("/api/v1/tables/{id}/status", id)
                .body(new UpdateTableStatusCommand(status))
                .retrieve()
                .body(TableView.class);
        return Objects.requireNonNull(table, "Table service returned an empty response body");
    }

    private record UpdateTableStatusCommand(TableStatus status) {
    }
}
