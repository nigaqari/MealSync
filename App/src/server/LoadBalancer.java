package server;

import common.Restaurant;
import java.util.Collection;

public class LoadBalancer {
    public Restaurant selectRestaurant(Collection<Restaurant> restaurants) {
        Restaurant selected = null;
        int lowestLoad = Integer.MAX_VALUE;
        for (Restaurant restaurant : restaurants) {
            if (restaurant.isAvailable() && restaurant.getCurrentWorkload() < lowestLoad) {
                lowestLoad = restaurant.getCurrentWorkload();
                selected = restaurant;
            }
        }
        return selected;
    }
}
