package server;

import common.Order;
import common.OrderStatus;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class OrderManager {
    private final Map<String, Order> orders;

    public OrderManager() {
        this.orders = new ConcurrentHashMap<>();
    }

    public void addOrder(Order order) {
        orders.put(order.getOrderId(), order);
    }

    public Order getOrder(String orderId) {
        return orders.get(orderId);
    }

    public void updateOrderStatus(String orderId, OrderStatus status) {
        Order order = orders.get(orderId);
        if (order != null) {
            order.setStatus(status);
        }
    }

    public List<Order> getAllOrders() {
        return new ArrayList<>(orders.values());
    }

    public int getActiveOrderCount() {
        int count = 0;
        for (Order order : orders.values()) {
            OrderStatus status = order.getStatus();
            if (status != OrderStatus.DELIVERED && status != OrderStatus.CANCELLED) {
                count++;
            }
        }
        return count;
    }

    public int getCompletedOrderCount() {
        int count = 0;
        for (Order order : orders.values()) {
            if (order.getStatus() == OrderStatus.DELIVERED) {
                count++;
            }
        }
        return count;
    }
}
