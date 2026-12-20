package com.smartinventorymanagement.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "inventory_items")
public class InventoryItem {

    @Id
    private String id;
    private String name;
    private int quantity;
    private double price;
    private String category = "General";
    private int reorderLevel = 5;
    private Long revision;
    private boolean archived;
    private int archivedQuantity;

    public int getArchivedQuantity() { return archivedQuantity; }
    private java.util.List<Movement> history = new java.util.ArrayList<>();

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public int getReorderLevel() { return reorderLevel; }
    public void setReorderLevel(int reorderLevel) { this.reorderLevel = reorderLevel; }
    public boolean isLowStock() { return quantity < reorderLevel; }
    public Long getRevision() { return revision; }
    public boolean isArchived() { return archived; }
    public java.util.List<Movement> getHistory() { return history; }

    public InventoryItem() {}

    public InventoryItem(String name, int quantity, double price) {
        this.name = name;
        this.quantity = quantity;
        this.price = price;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) { this.id = id; }

    public String getName() {
        return name;
    }

    public void setName(String name) { this.name = name; }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) { this.quantity = quantity; }

    public double getPrice() { return price; }

    public void setPrice(double price) { this.price = price; }

}
