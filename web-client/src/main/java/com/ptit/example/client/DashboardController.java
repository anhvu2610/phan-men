package com.ptit.example.client;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.context.annotation.Profile;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
@Profile("!demo")
public class DashboardController {
    private final MenuApiClient menuApiClient;
    private final TableApiClient tableApiClient;
    private final OrderApiClient orderApiClient;

    public DashboardController(
            MenuApiClient menuApiClient,
            TableApiClient tableApiClient,
            OrderApiClient orderApiClient) {
        this.menuApiClient = menuApiClient;
        this.tableApiClient = tableApiClient;
        this.orderApiClient = orderApiClient;
    }

    @GetMapping("/")
    public String dashboard(Model model) {
        loadDashboard(model);
        return "dashboard";
    }

    @PostMapping("/orders")
    public String createOrder(
            @Valid @ModelAttribute("orderForm") CreateOrderForm form,
            BindingResult bindingResult,
            Model model) {
        if (bindingResult.hasErrors()) {
            loadDashboard(model);
            return "dashboard";
        }

        List<OrderApiClient.ItemCommand> items = form.getItems().stream()
                .filter(OrderLineForm::isSelected)
                .map(item -> new OrderApiClient.ItemCommand(item.getMenuItemId(), item.getQuantity()))
                .toList();
        if (items.isEmpty()) {
            bindingResult.rejectValue("items", "items.required", "Chọn ít nhất một món.");
            loadDashboard(model);
            return "dashboard";
        }

        OrderApiClient.OrderView order = orderApiClient.create(new OrderApiClient.CreateOrderCommand(
                form.getTableId(),
                form.getPaymentMethod(),
                items));
        return "redirect:/orders/" + order.id();
    }

    @GetMapping("/orders/{id}")
    public String orderDetails(@PathVariable Long id, Model model) {
        model.addAttribute("order", orderApiClient.getById(id));
        model.addAttribute("reviewForm", new CustomerReviewForm());
        return "order-detail";
    }

    @GetMapping("/orders/{id}/invoice")
    public String invoice(@PathVariable Long id, Model model) {
        model.addAttribute("order", orderApiClient.getById(id));
        return "invoice";
    }

    @PostMapping("/orders/{id}/status")
    public String updateOrderStatus(@PathVariable Long id, @RequestParam String status) {
        orderApiClient.updateStatus(id, status);
        return "redirect:/orders/" + id;
    }

    @PostMapping("/orders/{id}/reviews")
    public String submitReview(
            @PathVariable Long id,
            @Valid @ModelAttribute("reviewForm") CustomerReviewForm form,
            BindingResult bindingResult,
            Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("order", orderApiClient.getById(id));
            return "order-detail";
        }
        orderApiClient.submitReview(
                id,
                new OrderApiClient.ReviewCommand(form.getCustomerName(), form.getRating(), form.getComment()));
        return "redirect:/orders/" + id;
    }

    @PostMapping("/tables/{id}/status")
    public String updateTableStatus(
            @PathVariable Long id,
            @RequestParam TableStatus status) {
        tableApiClient.updateStatus(id, status);
        return "redirect:/";
    }

    private void loadDashboard(Model model) {
        List<MenuItemView> menuItems = menuApiClient.listAvailable();
        model.addAttribute("menuItems", menuItems);
        model.addAttribute("tables", tableApiClient.list());
        model.addAttribute("kitchenQueue", orderApiClient.getKitchenQueue());
        if (!model.containsAttribute("orderForm")) {
            model.addAttribute("orderForm", new CreateOrderForm(menuItems.stream()
                    .map(item -> new OrderLineForm(item.id(), false, 1))
                    .toList()));
        }
    }
}
