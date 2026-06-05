package common;

public class Driver extends User {
    private static final long serialVersionUID = 1L;

    private DriverStatus status;
    private boolean isAvailable;
    private String currentOrderId;
    private double x;
    private double y;
    private double totalEarnings;
    private int completedDeliveries;

    public Driver(String id, String name, String email, double x, double y) {
        super(id, name, email, UserRole.DRIVER);
        this.status = DriverStatus.OFFLINE;
        this.isAvailable = false;
        this.x = x;
        this.y = y;
        this.totalEarnings = 0.0;
        this.completedDeliveries = 0;
    }

    public DriverStatus getStatus() {
        return status;
    }

    public void setStatus(DriverStatus status) {
        this.status = status;
    }

    public boolean isAvailable() {
        return isAvailable;
    }

    public void setAvailable(boolean available) {
        isAvailable = available;
    }

    public String getCurrentOrderId() {
        return currentOrderId;
    }

    public void setCurrentOrderId(String currentOrderId) {
        this.currentOrderId = currentOrderId;
    }

    public double getX() {
        return x;
    }

    public void setX(double x) {
        this.x = x;
    }

    public double getY() {
        return y;
    }

    public void setY(double y) {
        this.y = y;
    }

    public double getTotalEarnings() {
        return totalEarnings;
    }

    public void addEarnings(double amount) {
        this.totalEarnings += amount;
    }

    public int getCompletedDeliveries() {
        return completedDeliveries;
    }

    public void incrementCompletedDeliveries() {
        this.completedDeliveries++;
    }
}
