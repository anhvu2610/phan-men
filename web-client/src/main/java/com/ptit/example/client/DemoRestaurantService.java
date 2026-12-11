package com.ptit.example.client;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("demo")
public class DemoRestaurantService {
    private final List<MenuItemView> menuItems = List.of(
            new MenuItemView(1L, "Phở bò", "Món chính", "Nước dùng hầm xương, bò tái",
                    new BigDecimal("69000.00"), true, 12),
            new MenuItemView(2L, "Bún chả", "Món chính", "Thịt nướng, bún tươi và rau",
                    new BigDecimal("75000.00"), true, 15),
            new MenuItemView(3L, "Gỏi cuốn", "Khai vị", "Tôm, thịt và rau cuốn",
                    new BigDecimal("45000.00"), true, 8),
            new MenuItemView(4L, "Trà sen", "Đồ uống", "Trà sen lạnh pha tại quán",
                    new BigDecimal("32000.00"), true, 3));
    private final List<TableView> tables = new ArrayList<>(List.of(
            new TableView(1L, "A01", 2, "AVAILABLE"),
            new TableView(2L, "A02", 2, "OCCUPIED"),
            new TableView(3L, "B01", 4, "AVAILABLE"),
            new TableView(4L, "B02", 4, "RESERVED"),
            new TableView(5L, "C01", 6, "AVAILABLE")));
    private final Map<Long, OrderApiClient.OrderView> orders = new ConcurrentHashMap<>();
    private final AtomicLong orderIds = new AtomicLong(9000);

    public List<MenuItemView> listMenuItems() {
        return menuItems;
    }

    public synchronized List<TableView> listTables() {
        return List.copyOf(tables);
    }

    public synchronized TableView updateTableStatus(Long id, TableStatus status) {
        for (int index = 0; index < tables.size(); index++) {
            TableView table = tables.get(index);
            if (table.id().equals(id)) {
                TableView updated = new TableView(table.id(), table.tableNumber(), table.seats(), status.name());
                tables.set(index, updated);
                return updated;
            }
        }
        throw new IllegalArgumentException("Table " + id + " does not exist in demo data");
    }

    public OrderApiClient.OrderView createOrder(CreateOrderForm form) {
        TableView table = listTables().stream()
                .filter(candidate -> candidate.id().equals(form.getTableId()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Selected table does not exist"));

        List<OrderApiClient.OrderItemView> items = form.getItems().stream()
                .filter(OrderLineForm::isSelected)
                .map(selection -> {
                    MenuItemView item = menuItems.stream()
                            .filter(menuItem -> menuItem.id().equals(selection.getMenuItemId())
                                    && menuItem.available())
                            .findFirst()
                            .orElseThrow(() -> new IllegalArgumentException(
                                    "Selected menu item is unavailable"));
                    return new OrderApiClient.OrderItemView(
                            item.id(),
                            item.name(),
                            item.price(),
                            selection.getQuantity(),
                            item.preparationMinutes(),
                            item.price().multiply(BigDecimal.valueOf(selection.getQuantity())));
                })
                .toList();
        if (items.isEmpty()) {
            throw new IllegalArgumentException("Select at least one menu item");
        }
        BigDecimal total = items.stream()
                .map(item -> item.unitPrice().multiply(BigDecimal.valueOf(item.quantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long preparationMinutes = items.stream()
                .mapToLong(item -> (long) item.preparationMinutes() * item.quantity())
                .sum();
        String paymentStatus = form.getPaymentMethod() == PaymentMethod.DEMO_CARD ? "SUCCEEDED" : "PENDING";
        long id = orderIds.incrementAndGet();
        OffsetDateTime createdAt = OffsetDateTime.now();
        OrderApiClient.OrderView order = new OrderApiClient.OrderView(
                id,
                table.id(),
                "CREATED",
                form.getPaymentMethod().name(),
                paymentStatus,
                total,
                createdAt,
                items,
                preparationMinutes,
                1,
                preparationMinutes,
                createdAt.plusMinutes(preparationMinutes),
                null);
        orders.put(id, order);
        return order;
    }

    public OrderApiClient.OrderView getOrder(Long id) {
        OrderApiClient.OrderView order = orders.get(id);
        if (order == null) {
            throw new IllegalArgumentException("Demo order " + id + " does not exist");
        }
        return order;
    }
}
