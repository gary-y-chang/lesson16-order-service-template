package com.example.order;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

/** POST /api/orders 的請求內容；驗證失敗時回傳 400 Bad Request。 */
public record CreateOrderRequest(
        @NotBlank String item,
        @Positive int quantity) {
}
