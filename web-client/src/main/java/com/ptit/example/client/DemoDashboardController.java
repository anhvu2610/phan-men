package com.ptit.example.client;

import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import java.util.List;

@Controller
@Profile("demo")
public class DemoDashboardController {
    private final DemoRestaurantService demoService;

    public DemoDashboardController(DemoRestaurantService demoService) {
        this.demoService = demoService;
    }

    @GetMapping("/")
    public String dashboard(@RequestParam(required = false) Long created, Model model) {
        loadDashboard(model);
        if (created != null) {
            model.addAttribute("createdOrder", demoService.getOrder(created));
        }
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
        OrderApiClient.OrderView order = demoService.createOrder(form);
        return "redirect:/?created=" + order.id();
    }

    @PostMapping("/tables/{id}/status")
    public String updateTableStatus(
            @PathVariable Long id,
            @RequestParam TableStatus status) {
        demoService.updateTableStatus(id, status);
        return "redirect:/";
    }

    private void loadDashboard(Model model) {
        model.addAttribute("menuItems", demoService.listMenuItems());
        model.addAttribute("tables", demoService.listTables());
        model.addAttribute("kitchenQueue", List.of());
        model.addAttribute("demo", true);
        if (!model.containsAttribute("orderForm")) {
            model.addAttribute("orderForm", new CreateOrderForm(demoService.listMenuItems().stream()
                    .map(item -> new OrderLineForm(item.id(), false, 1))
                    .toList()));
        }
    }
}
