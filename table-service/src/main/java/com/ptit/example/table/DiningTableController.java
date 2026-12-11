package com.ptit.example.table;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tables")
public class DiningTableController {
    private final DiningTableService service;

    public DiningTableController(DiningTableService service) {
        this.service = service;
    }

    @GetMapping
    public List<DiningTableResponse> list() {
        return service.list();
    }

    @GetMapping("/{id}")
    public DiningTableResponse getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @PatchMapping("/{id}/status")
    public DiningTableResponse updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateTableStatusRequest request) {
        return service.updateStatus(id, request.status());
    }
}
