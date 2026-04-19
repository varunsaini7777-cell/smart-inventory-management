package com.smartinventorymanagement.controller;

import com.smartinventorymanagement.model.InventoryItem;
import com.smartinventorymanagement.service.InventoryService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
@RequestMapping("/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping("/list")
    public String list(Model model) {
        List<InventoryItem> items = inventoryService.getAllItems();
        model.addAttribute("items", items);
        return "inventory/list";
    }

    @GetMapping("/add")
    public String addForm(Model model) {
        model.addAttribute("item", new InventoryItem());
        return "inventory/add";
    }

    @PostMapping("/add")
    public String addItem(@ModelAttribute InventoryItem item) {
        inventoryService.addItem(item);
        return "redirect:/inventory/list";
    }

    @GetMapping("/edit/{id}")
    public String editForm(@PathVariable String id, Model model) {
        InventoryItem item = inventoryService.getItemById(id);
        if (item == null) {
            return "redirect:/inventory/list";
        }

        model.addAttribute("item", item);
        return "inventory/edit";
    }

    @PostMapping("/edit/{id}")
    public String editItem(@PathVariable String id, @ModelAttribute InventoryItem updatedItem) {
        InventoryItem existingItem = inventoryService.getItemById(id);
        if (existingItem == null) {
            return "redirect:/inventory/list";
        }

        existingItem.setName(updatedItem.getName());
        existingItem.setQuantity(updatedItem.getQuantity());
        existingItem.setPrice(updatedItem.getPrice());
        inventoryService.addItem(existingItem);
        return "redirect:/inventory/list";
    }

    @PostMapping("/delete/{id}")
    public String deleteItem(@PathVariable String id) {
        inventoryService.deleteItem(id);
        return "redirect:/inventory/list";
    }

    @GetMapping("/sell")
    public String sellForm(Model model) {
        model.addAttribute("items", inventoryService.getAllItems());
        return "inventory/sell";
    }

    @PostMapping("/sell")
    public String sellItem(@RequestParam String itemId, @RequestParam int quantity) {
        InventoryItem item = inventoryService.getItemById(itemId);
        if (item != null) {
            item.setQuantity(Math.max(0, item.getQuantity() - quantity));
            inventoryService.addItem(item);
        }

        return "redirect:/inventory/list";
    }

    @GetMapping("/restock")
    public String restockForm(Model model) {
        model.addAttribute("items", inventoryService.getAllItems());
        return "inventory/restock";
    }

    @PostMapping("/restock")
    public String restockItem(@RequestParam String itemId, @RequestParam int quantity) {
        InventoryItem item = inventoryService.getItemById(itemId);
        if (item != null) {
            item.setQuantity(item.getQuantity() + quantity);
            inventoryService.addItem(item);
        }

        return "redirect:/inventory/list";
    }

    @GetMapping("/low-stock")
    public String lowStock(Model model) {
        model.addAttribute("lowStock", inventoryService.getLowStockInventory());
        return "inventory/low-stock";
    }
}
