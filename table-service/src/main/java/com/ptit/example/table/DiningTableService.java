package com.ptit.example.table;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DiningTableService {
    private final DiningTableRepository repository;

    public DiningTableService(DiningTableRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<DiningTableResponse> list() {
        return repository.findAllByOrderByTableNumberAsc()
                .stream()
                .map(DiningTableResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public DiningTableResponse getById(Long id) {
        return DiningTableResponse.from(find(id));
    }

    @Transactional
    public DiningTableResponse updateStatus(Long id, TableStatus status) {
        DiningTable table = find(id);
        table.changeStatus(status);
        return DiningTableResponse.from(table);
    }

    private DiningTable find(Long id) {
        return repository.findById(id).orElseThrow(() -> new DiningTableNotFoundException(id));
    }
}
