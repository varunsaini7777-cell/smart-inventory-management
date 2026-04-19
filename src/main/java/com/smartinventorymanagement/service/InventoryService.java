package com.smartinventorymanagement.service;

import com.smartinventorymanagement.model.InventoryItem;
import com.smartinventorymanagement.repository.InventoryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class InventoryService {

    private static final Logger logger = LoggerFactory.getLogger(InventoryService.class);

    private final InventoryRepository repo;
    private final Map<String, InventoryItem> fallbackStore = new ConcurrentHashMap<>();
    private final AtomicBoolean fallbackNoticeLogged = new AtomicBoolean(false);

    public InventoryService(InventoryRepository repo) {
        this.repo = repo;
    }

    public List<InventoryItem> getAllItems() {
        try {
            return repo.findAll();
        } catch (Exception ex) {
            logFallback(ex);
            return new ArrayList<>(fallbackStore.values());
        }
    }

    public InventoryItem addItem(InventoryItem item) {
        if (item == null) {
            return null;
        }

        try {
            return repo.save(item);
        } catch (Exception ex) {
            logFallback(ex);
            return saveToFallback(item);
        }
    }

    public InventoryItem getItemById(String id) {
        if (id == null || id.isBlank()) {
            return null;
        }

        try {
            return repo.findById(id).orElse(null);
        } catch (Exception ex) {
            logFallback(ex);
            return fallbackStore.get(id);
        }
    }

    public void deleteItem(String id) {
        if (id == null || id.isBlank()) {
            return;
        }

        try {
            repo.deleteById(id);
        } catch (Exception ex) {
            logFallback(ex);
            fallbackStore.remove(id);
        }
    }

    public int getLowStockItems() {
        return getLowStockInventory().size();
    }

    public int getTotalItems() {
        return getAllItems().size();
    }

    public int getTotalUnitsInStock() {
        return getAllItems().stream().mapToInt(InventoryItem::getQuantity).sum();
    }

    public double getTotalInventoryValue() {
        return getAllItems().stream()
                .mapToDouble(item -> item.getPrice() * item.getQuantity())
                .sum();
    }

    public int getSoldToday() {
        // Placeholder for simplicity; implement real logic as needed
        return 0;
    }

    public List<InventoryItem> getLowStockInventory() {
        return getAllItems().stream().filter(item -> item.getQuantity() < 5).toList();
    }

    private InventoryItem saveToFallback(InventoryItem item) {
        if (item.getId() == null || item.getId().isBlank()) {
            item.setId(UUID.randomUUID().toString());
        }

        fallbackStore.put(item.getId(), item);
        return item;
    }

    private void logFallback(Exception ex) {
        if (fallbackNoticeLogged.compareAndSet(false, true)) {
            logger.warn("MongoDB is unavailable. The app will use in-memory storage for this session. Cause: {}", ex.getMessage());
        }
    }
}
