package com.smartinventorymanagement.controller;

import com.smartinventorymanagement.model.InventoryItem;
import com.smartinventorymanagement.model.Movement;
import com.smartinventorymanagement.service.InventoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Comparator;
import java.util.List;

@Controller
public class ViewController {

    private final InventoryService inventoryService;

    @Autowired
    public ViewController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    // Dashboard with stats
    @GetMapping("/")
    public String dashboard(Model model) {
        List<InventoryItem> items = inventoryService.getAllItems().stream()
                .sorted(Comparator.comparingInt(InventoryItem::getQuantity).reversed())
                .toList();

        var alerts = items.stream().filter(InventoryItem::isLowStock)
                .sorted(Comparator.comparingInt(InventoryItem::getQuantity)).toList();
        model.addAttribute("items", items);
        var start = java.time.LocalDate.now(Movement.ZONE).atStartOfDay(Movement.ZONE).toInstant();
        var sales = inventoryService.history(null).stream()
                .filter(e -> !e.time().isBefore(start) && "Sale".equals(e.type())).toList();
        model.addAttribute("todayUnits", sales.stream().mapToLong(e -> -(long) e.change()).sum());
        model.addAttribute("todayRevenue", sales.stream().map(Movement::revenue)
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add));
        model.addAttribute("alerts", alerts);
        model.addAttribute("totalItems", items.size());
        model.addAttribute("lowStock", alerts.size());
        model.addAttribute("totalUnits", items.stream().mapToLong(InventoryItem::getQuantity).sum());
        model.addAttribute("inventoryValue", items.stream()
                .mapToDouble(i -> i.getPrice() * i.getQuantity()).sum());
        return "inventory/dashboard";
    }

    // Inventory list page
    @GetMapping("/list")
    public String list(Model model) {
        model.addAttribute("items", inventoryService.getAllItems());
        return "inventory/list";
    }

    // Add item page
    @GetMapping("/add")
    public String add() {
        return "inventory/add";
    }

    // Sell item page
    @GetMapping("/sell")
    public String sell(Model model) {
        model.addAttribute("items", inventoryService.getAllItems());
        return "inventory/sell";
    }

    // Restock item page
    @GetMapping("/restock")
    public String restock(Model model) {
        model.addAttribute("items", inventoryService.getAllItems());
        return "inventory/restock";
    }
}
