package com.smartinventorymanagement;

import com.smartinventorymanagement.service.InventoryService;
import org.bson.Document;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class InventoryWorkflowTest {
    private static final String DATABASE = "inventory_test_" + UUID.randomUUID();

    @DynamicPropertySource
    static void testDatabase(DynamicPropertyRegistry properties) {
        properties.add("spring.data.mongodb.uri", () -> "mongodb://localhost:27017/" + DATABASE);
        properties.add("spring.data.mongodb.database", () -> DATABASE);
    }

    @Autowired MockMvc mvc;
    @Autowired MongoTemplate mongo;
    @Autowired InventoryService service;

    @BeforeEach
    void isolated() {
        assertThat(mongo.getDb().getName()).isEqualTo(DATABASE);
    }

    @AfterEach
    void clean() {
        if (DATABASE.equals(mongo.getDb().getName())) mongo.getDb().drop();
    }

    @Test
    void reportsKeepSalePriceAndHistoryAfterArchiving() throws Exception {
        mvc.perform(post("/inventory/add").param("name", "Cable").param("category", "Parts")
                .param("reorderLevel", "8").param("quantity", "9").param("price", "12.45"))
                .andExpect(status().is3xxRedirection());
        String id = service.getAllItems().get(0).getId();
        mvc.perform(post("/inventory/sell").param("itemId", id).param("quantity", "3"))
                .andExpect(flash().attributeExists("notice"));
        mvc.perform(get("/inventory/low-stock")).andExpect(content().string(containsString("Cable")));
        mvc.perform(post("/inventory/sell").param("itemId", id).param("quantity", "7"))
                .andExpect(flash().attributeExists("error"));
        mvc.perform(post("/inventory/restock").param("itemId", id).param("quantity", "4"))
                .andExpect(flash().attributeExists("notice"));
        mvc.perform(post("/inventory/edit/" + id).param("revision", "2").param("name", "Cable")
                .param("quantity", "10").param("price", "30")).andExpect(flash().attributeExists("notice"));
        mvc.perform(post("/inventory/delete/" + id)).andExpect(flash().attributeExists("notice"));
        assertThat(service.getAllItems()).isEmpty();
        assertThat(service.history(id)).hasSize(5);
        mvc.perform(get("/reports")).andExpect(status().isOk()).andExpect(model().attribute("sold", 3L))
                .andExpect(model().attribute("received", 4L)).andExpect(content().string(containsString("37.35")));
        mvc.perform(get("/reports.csv").param("search", "parts").param("type", "Sale"))
                .andExpect(content().string(containsString("Sale,-3,6,12.45,37.35")))
                .andExpect(content().string(not(containsString("Restock"))));
        mvc.perform(get("/")).andExpect(model().attribute("todayUnits", 3L));
        mvc.perform(get("/inventory/archive")).andExpect(content().string(containsString("10 units")));
        mvc.perform(post("/inventory/restore/" + id)).andExpect(flash().attributeExists("notice"));
        assertThat(service.getItemById(id).getQuantity()).isEqualTo(10);
        assertThat(service.restore(id)).isFalse();
        mvc.perform(get("/reports")).andExpect(model().attribute("received", 4L))
                .andExpect(content().string(containsString("Restored")));
    }

    @Test
    void legacyItemSupportsFirstUpdateAndRejectsStaleCopies() throws Exception {
        mongo.getCollection("inventory_items").insertOne(new Document("name", "Original")
                .append("price", 15.0).append("quantity", 10));
        var old = service.getAllItems().get(0);
        assertThat(old.getReorderLevel()).isEqualTo(5);
        mvc.perform(post("/inventory/sell").param("itemId", old.getId()).param("quantity", "2"))
                .andExpect(flash().attributeExists("notice"));
        assertThat(service.record(old, "Edited", 10)).isFalse();
        mvc.perform(post("/inventory/edit/" + old.getId()).param("name", "Original")
                .param("quantity", "10").param("price", "15")).andExpect(flash().attributeExists("error"));
        assertThat(service.getItemById(old.getId()).getQuantity()).isEqualTo(8);
        assertThat(service.history(null)).hasSize(1);
    }
}
