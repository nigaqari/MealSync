package common;

import java.util.ArrayList;
import java.util.List;

public class Customer extends User {
    private static final long serialVersionUID = 1L;

    private String deliveryAddress;
    private String phoneNumber;
    private List<String> orderHistory;

    public Customer(String id, String name, String email, String deliveryAddress, String phoneNumber) {
        super(id, name, email, UserRole.CUSTOMER);
        this.deliveryAddress = deliveryAddress;
        this.phoneNumber = phoneNumber;
        this.orderHistory = new ArrayList<>();
    }

    public String getDeliveryAddress() {
        return deliveryAddress;
    }

    public void setDeliveryAddress(String deliveryAddress) {
        this.deliveryAddress = deliveryAddress;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public List<String> getOrderHistory() {
        return orderHistory;
    }

    public void addOrderToHistory(String orderId) {
        this.orderHistory.add(orderId);
    }
}
