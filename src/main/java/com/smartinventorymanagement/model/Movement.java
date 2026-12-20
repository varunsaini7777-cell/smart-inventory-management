package com.smartinventorymanagement.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public record Movement(Instant time, String type, String name, String category,
                       int change, int balance, double price) {
    public static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm")
            .withZone(ZONE);

    public String timestamp() { return FORMAT.format(time); }

    public BigDecimal revenue() {
        return "Sale".equals(type)
                ? BigDecimal.valueOf(price).multiply(BigDecimal.valueOf(-(long) change))
                : BigDecimal.ZERO;
    }
}
