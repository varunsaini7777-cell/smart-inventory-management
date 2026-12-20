package com.smartinventorymanagement.controller;

import com.smartinventorymanagement.model.InventoryItem;
import com.smartinventorymanagement.service.InventoryService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Controller
@RequestMapping("/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @InitBinder("inventoryItem")
    void productFields(org.springframework.web.bind.WebDataBinder binder) {
        binder.setAllowedFields("name", "quantity", "price", "category", "reorderLevel");
    }

    @ExceptionHandler(org.springframework.dao.DataAccessException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    @ResponseBody
    String unavailable() {
        return "Database unavailable. Check inventory and history before retrying.";
    }

    private String save(InventoryItem item, String type, int before, RedirectAttributes redirect) {
        if (!inventoryService.record(item, type, before)) {
            redirect.addFlashAttribute("error", "This item changed. Review the latest stock and try again.");
        } else {
            redirect.addFlashAttribute("notice", type + " recorded for " + item.getName() + ".");
        }
        return "redirect:/inventory/list";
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
        validate(item);
        inventoryService.create(item);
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
    public String editItem(@PathVariable String id, @ModelAttribute InventoryItem updatedItem,
                           @RequestParam(required = false) Long revision, RedirectAttributes redirect) {
        InventoryItem existingItem = inventoryService.getItemById(id);
        if (existingItem == null) {
            return "redirect:/inventory/list";
        }

        if (!java.util.Objects.equals(revision, existingItem.getRevision())) {
            redirect.addFlashAttribute("error", "Stock changed while you were editing. Open the item again.");
            return "redirect:/inventory/list";
        }
        validate(updatedItem);
        int before = existingItem.getQuantity();
        existingItem.setCategory(updatedItem.getCategory());
        existingItem.setReorderLevel(updatedItem.getReorderLevel());
        existingItem.setName(updatedItem.getName());
        existingItem.setQuantity(updatedItem.getQuantity());
        existingItem.setPrice(updatedItem.getPrice());
        return save(existingItem, "Edited", before, redirect);
    }

    @PostMapping("/delete/{id}")
    public String deleteItem(@PathVariable String id, RedirectAttributes redirect) {
        InventoryItem item = inventoryService.getItemById(id);
        if (item == null) return "redirect:/inventory/list";
        int before = item.getQuantity();
        item.setQuantity(0);
        return save(item, "Archived", before, redirect);
    }

    @GetMapping("/archive")
    public String archive(Model model) {
        model.addAttribute("items", inventoryService.archived());
        return "inventory/archive";
    }

    @PostMapping("/restore/{id}")
    public String restore(@PathVariable String id, RedirectAttributes redirect) {
        if (inventoryService.restore(id)) {
            redirect.addFlashAttribute("notice", "Item restored with its previous stock.");
        } else {
            redirect.addFlashAttribute("error", "This item is no longer in the archive.");
        }
        return "redirect:/inventory/list";
    }

    @GetMapping("/sell")
    public String sellForm(Model model) {
        model.addAttribute("items", inventoryService.getAllItems());
        return "inventory/sell";
    }

    @PostMapping("/sell")
    public String sellItem(@RequestParam String itemId, @RequestParam int quantity,
                              RedirectAttributes redirect) {
        InventoryItem item = inventoryService.getItemById(itemId);
        if (item == null || quantity <= 0 || quantity > item.getQuantity()) {
            redirect.addAttribute("itemId", itemId);
            redirect.addFlashAttribute("error", item == null ? "Select an existing item."
                    : quantity <= 0 ? "Enter a positive quantity." : "There are not enough units for this sale.");
            return "redirect:/inventory/sell";
        }
        int before = item.getQuantity();
        item.setQuantity(before - quantity);
        return save(item, "Sale", before, redirect);
    }

    @GetMapping("/restock")
    public String restockForm(Model model) {
        model.addAttribute("items", inventoryService.getAllItems());
        return "inventory/restock";
    }

    @PostMapping("/restock")
    public String restockItem(@RequestParam String itemId, @RequestParam int quantity,
                              RedirectAttributes redirect) {
        InventoryItem item = inventoryService.getItemById(itemId);
        if (item == null || quantity <= 0 || quantity > Integer.MAX_VALUE - item.getQuantity()) {
            redirect.addAttribute("itemId", itemId);
            redirect.addFlashAttribute("error", item == null ? "Select an existing item."
                    : quantity <= 0 ? "Enter a positive quantity." : "This quantity exceeds the stock limit.");
            return "redirect:/inventory/restock";
        }
        int before = item.getQuantity();
        item.setQuantity(before + quantity);
        return save(item, "Restock", before, redirect);
    }

    @GetMapping("/low-stock")
    public String lowStock(Model model) {
        model.addAttribute("lowStock", inventoryService.getLowStockInventory());
        return "inventory/low-stock";
    }

    private void validate(InventoryItem item) {
        if (item.getName() == null || item.getName().isBlank() || item.getQuantity() < 0
                || item.getReorderLevel() < 1 || !Double.isFinite(item.getPrice()) || item.getPrice() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid inventory item");
        }
        item.setName(item.getName().strip());
        item.setCategory(item.getCategory() == null || item.getCategory().isBlank()
                ? "General" : item.getCategory().strip());
    }
}
