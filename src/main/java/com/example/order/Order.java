package com.example.order;

import java.time.Instant;

/** 一筆訂單。record 會自動產生建構子、getter、equals／hashCode 與 toString。 */
public record Order(long id, String item, int quantity, String status, Instant createdAt) {
}
