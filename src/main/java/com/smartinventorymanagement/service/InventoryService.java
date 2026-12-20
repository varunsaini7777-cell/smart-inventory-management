package com.smartinventorymanagement.service;

import com.smartinventorymanagement.model.InventoryItem;
import com.smartinventorymanagement.model.Movement;
import com.smartinventorymanagement.repository.InventoryRepository;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@Service
public class InventoryService {
    private final InventoryRepository repo;
    private final MongoTemplate mongo;

    public InventoryService(InventoryRepository repo, MongoTemplate mongo) {
        this.repo = repo;
        this.mongo = mongo;
    }

    private Query active() {
        Query query = Query.query(Criteria.where("archived").ne(true));
        query.fields().exclude("history");
        return query;
    }

    public List<InventoryItem> getAllItems() {
        return mongo.find(active(), InventoryItem.class);
    }

    public InventoryItem getItemById(String id) {
        return mongo.findOne(active().addCriteria(Criteria.where("_id").is(id)), InventoryItem.class);
    }

    public List<InventoryItem> archived() {
        Query query = Query.query(Criteria.where("archived").is(true));
        query.fields().exclude("history");
        return mongo.find(query, InventoryItem.class);
    }

    public boolean restore(String id) {
        Query query = Query.query(Criteria.where("_id").is(id).and("archived").is(true));
        query.fields().exclude("history");
        InventoryItem item = mongo.findOne(query, InventoryItem.class);
        if (item == null) return false;
        item.setQuantity(item.getArchivedQuantity());
        return record(item, "Restored", 0);
    }

    public List<InventoryItem> getLowStockInventory() {
        return getAllItems().stream().filter(InventoryItem::isLowStock)
                .sorted(Comparator.comparingInt(InventoryItem::getQuantity)).toList();
    }

    public List<Movement> history(String itemId) {
        Query query = new Query();
        if (itemId != null && !itemId.isBlank()) query.addCriteria(Criteria.where("_id").is(itemId));
        query.fields().include("history");
        return mongo.find(query, InventoryItem.class).stream()
                .flatMap(item -> item.getHistory().stream())
                .sorted(Comparator.comparing(Movement::time).reversed()).toList();
    }

    public void create(InventoryItem form) {
        InventoryItem item = new InventoryItem(form.getName(), form.getQuantity(), form.getPrice());
        item.setCategory(form.getCategory());
        item.setReorderLevel(form.getReorderLevel());
        item.getHistory().add(event(item, "Created", 0));
        repo.insert(item);
    }

    private Movement event(InventoryItem item, String type, int before) {
        return new Movement(Instant.now(), type, item.getName(), item.getCategory(),
                item.getQuantity() - before, item.getQuantity(), item.getPrice());
    }

    // The stock change and its history entry commit together on standalone MongoDB.
    public boolean record(InventoryItem item, String type, int before) {
        Criteria current = Criteria.where("_id").is(item.getId()).and("revision").is(item.getRevision());
        Criteria archived = current.and("archived");
        Query query = Query.query("Restored".equals(type) ? archived.is(true) : archived.ne(true));
        Update update = new Update().set("quantity", item.getQuantity())
                .set("name", item.getName()).set("price", item.getPrice())
                .set("category", item.getCategory()).set("reorderLevel", item.getReorderLevel())
                .set("archived", "Archived".equals(type))
                .inc("revision", 1L).push("history", event(item, type, before));
        if ("Archived".equals(type)) update.set("archivedQuantity", before);
        if ("Restored".equals(type)) update.unset("archivedQuantity");
        return mongo.updateFirst(query, update, InventoryItem.class).getModifiedCount() == 1;
    }
}
