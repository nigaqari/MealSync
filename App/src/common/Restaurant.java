package common;

import java.util.ArrayList;
import java.util.List;

public class Restaurant extends User {
    private static final long serialVersionUID = 1L;

    private List<FoodItem> menu;
    private int currentWorkload;
    private boolean isAvailable;
    private String cuisineType;
    private double x;
    private double y;

    public Restaurant(String id, String name, String email, String cuisineType, double x, double y) {
        super(id, name, email, UserRole.RESTAURANT);
        this.cuisineType = cuisineType;
        this.menu = new ArrayList<>();
        this.currentWorkload = 0;
        this.isAvailable = true;
        this.x = x;
        this.y = y;
    }

    public List<FoodItem> getMenu() {
        return menu;
    }

    public void addMenuItem(FoodItem item) {
        this.menu.add(item);
    }

    public int getCurrentWorkload() {
        return currentWorkload;
    }

    public void setCurrentWorkload(int currentWorkload) {
        this.currentWorkload = currentWorkload;
    }

    public void incrementWorkload() {
        this.currentWorkload++;
    }

    public void decrementWorkload() {
        if (this.currentWorkload > 0) {
            this.currentWorkload--;
        }
    }

    public boolean isAvailable() {
        return isAvailable;
    }

    public void setAvailable(boolean available) {
        isAvailable = available;
    }

    public String getCuisineType() {
        return cuisineType;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }
}
