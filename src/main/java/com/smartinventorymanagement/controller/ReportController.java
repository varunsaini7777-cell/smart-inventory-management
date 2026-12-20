package com.smartinventorymanagement.controller;

import com.smartinventorymanagement.model.Movement;
import com.smartinventorymanagement.service.InventoryService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Controller
public class ReportController {
    private final InventoryService service;

    public ReportController(InventoryService service) {
        this.service = service;
    }

    @GetMapping("/reports")
    public String reports(@RequestParam(defaultValue = "30") int days,
                          @RequestParam(defaultValue = "") String search,
                          @RequestParam(defaultValue = "") String type,
                          @RequestParam(defaultValue = "") String itemId, Model model) {
        if (!List.of(7, 30, 90, 0).contains(days)) days = 30;
        LocalDate today = LocalDate.now(Movement.ZONE);
        var start = days == 0 ? java.time.Instant.EPOCH
                : today.minusDays(days - 1).atStartOfDay(Movement.ZONE).toInstant();
        String term = search.strip().toLowerCase(Locale.ROOT);
        var events = service.history(itemId).stream()
                .filter(e -> !e.time().isBefore(start))
                .filter(e -> type.isEmpty() || e.type().equals(type))
                .filter(e -> (e.name() + " " + e.category()).toLowerCase(Locale.ROOT).contains(term))
                .toList();
        var sales = events.stream().filter(e -> e.type().equals("Sale")).toList();
        model.addAttribute("revenue", sales.stream().map(Movement::revenue)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        model.addAttribute("sold", sales.stream().mapToLong(e -> -(long) e.change()).sum());
        model.addAttribute("received", events.stream().filter(e -> e.type().equals("Restock"))
                .mapToLong(Movement::change).sum());
        var byProduct = sales.stream().collect(Collectors.groupingBy(Movement::name,
                Collectors.reducing(BigDecimal.ZERO, Movement::revenue, BigDecimal::add)));
        model.addAttribute("leaders", byProduct.entrySet().stream()
                .sorted(java.util.Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                .limit(5).toList());
        model.addAttribute("days", days);
        model.addAttribute("search", search);
        model.addAttribute("type", type);
        model.addAttribute("itemId", itemId);
        model.addAttribute("events", events);
        return "inventory/reports";
    }

    private List<Movement> filtered(int days, String search, String type, String itemId) {
        LocalDate today = LocalDate.now(Movement.ZONE);
        var start = days == 0 ? java.time.Instant.EPOCH
                : today.minusDays(days - 1).atStartOfDay(Movement.ZONE).toInstant();
        String term = search.strip().toLowerCase(Locale.ROOT);
        return service.history(itemId).stream()
                .filter(e -> !e.time().isBefore(start))
                .filter(e -> type.isEmpty() || e.type().equals(type))
                .filter(e -> (e.name() + " " + e.category()).toLowerCase(Locale.ROOT).contains(term))
                .toList();
    }

    @GetMapping("/reports.csv")
    public ResponseEntity<byte[]> export(@RequestParam(defaultValue = "30") int days,
                                         @RequestParam(defaultValue = "") String search,
                                         @RequestParam(defaultValue = "") String type,
                                         @RequestParam(defaultValue = "") String itemId) {
        if (!List.of(7, 30, 90, 0).contains(days)) days = 30;
        StringBuilder csv = new StringBuilder("\uFEFFTime (IST),Item,Category,Event,Change,Balance,Unit price (INR),Sales (INR)\r\n");
        for (Movement e : filtered(days, search, type, itemId)) {
            csv.append(cell(e.timestamp())).append(',').append(cell(e.name())).append(',')
                    .append(cell(e.category())).append(',').append(e.type()).append(',')
                    .append(e.change()).append(',').append(e.balance()).append(',')
                    .append(e.price()).append(',').append(e.revenue().toPlainString()).append("\r\n");
        }
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=stock-history.csv")
                .header(HttpHeaders.CONTENT_TYPE, "text/csv;charset=UTF-8")
                .body(csv.toString().getBytes(StandardCharsets.UTF_8));
    }

    private String cell(String value) {
        String clean = value.replaceAll("[\\p{Cntrl}]", " ").strip();
        if (!clean.isEmpty() && "=+-@".indexOf(clean.charAt(0)) >= 0) clean = "'" + clean;
        return "\"" + clean.replace("\"", "\"\"") + "\"";
    }
}
