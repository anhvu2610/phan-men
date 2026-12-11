package com.ptit.example.menu;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MenuItemService {
    private final MenuItemRepository repository;

    public MenuItemService(MenuItemRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<MenuItemResponse> listAvailable() {
        return repository.findByAvailableTrueOrderByCategoryAscNameAsc()
                .stream()
                .map(MenuItemResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public MenuItemResponse getById(Long id) {
        return repository.findById(id)
                .map(MenuItemResponse::from)
                .orElseThrow(() -> new MenuItemNotFoundException(id));
    }
}
