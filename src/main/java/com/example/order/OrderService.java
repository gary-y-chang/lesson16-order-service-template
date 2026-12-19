package com.example.order;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.stereotype.Service;

/**
 * 以記憶體保存訂單，讓範例專注在 CI/CD，不需要資料庫。
 * 注意：每個 Pod 各有一份資料，Pod 重啟後資料會重置。
 */
@Service
public class OrderService {

    private final Map<Long, Order> orders = new ConcurrentHashMap<>();
    private final AtomicLong nextId = new AtomicLong(1);

    public OrderService() {
        create(new CreateOrderRequest("咖啡豆", 2));
        create(new CreateOrderRequest("濾杯", 1));
    }

    public List<Order> findAll() {
        return orders.values().stream()
                .sorted(Comparator.comparingLong(Order::id))
                .toList();
    }

    public Optional<Order> findById(long id) {
        return Optional.ofNullable(orders.get(id));
    }

    public Order create(CreateOrderRequest request) {
        long id = nextId.getAndIncrement();
        Order order = new Order(id, request.item(), request.quantity(), "CREATED", Instant.now());
        orders.put(id, order);
        return order;
    }
}
