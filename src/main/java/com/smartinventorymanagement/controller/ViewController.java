package com.smartinventorymanagement.controller;

import com.smartinventorymanagement.model.InventoryItem;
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

        model.addAttribute("totalItems", inventoryService.getTotalItems());
        model.addAttribute("lowStock", inventoryService.getLowStockItems());
        model.addAttribute("totalUnits", inventoryService.getTotalUnitsInStock());
        model.addAttribute("inventoryValue", inventoryService.getTotalInventoryValue());
        model.addAttribute("itemNames", items.stream().map(InventoryItem::getName).toList());
        model.addAttribute("itemQuantities", items.stream().map(InventoryItem::getQuantity).toList());
        model.addAttribute("itemPrices", items.stream().map(InventoryItem::getPrice).toList());
        model.addAttribute("itemValues", items.stream()
                .map(item -> Math.round(item.getPrice() * item.getQuantity() * 100.0) / 100.0)
                .toList());
        model.addAttribute("hasInventoryData", !items.isEmpty());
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
