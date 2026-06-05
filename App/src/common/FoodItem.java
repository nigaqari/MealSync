package common;

import java.io.Serializable;

public class FoodItem implements Serializable {
    private static final long serialVersionUID = 1L;

    private String name;
    private double price;
    private String category;
    private int preparationTimeSeconds;

    public FoodItem(String name, double price, String category, int preparationTimeSeconds) {
        this.name = name;
        this.price = price;
        this.category = category;
        this.preparationTimeSeconds = preparationTimeSeconds;
    }

    public String getName() {
        return name;
    }

    public double getPrice() {
        return price;
    }

    public String getCategory() {
        return category;
    }

    public int getPreparationTimeSeconds() {
        return preparationTimeSeconds;
    }
}
