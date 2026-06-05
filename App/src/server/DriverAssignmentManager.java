package server;

import common.Driver;
import common.DriverStatus;
import common.Order;
import common.Restaurant;
import java.util.Collection;

public class DriverAssignmentManager {
    public synchronized Driver assignNearestDriver(Order order, Collection<Driver> drivers) {
        Restaurant restaurant = order.getRestaurant();
        double rx = restaurant.getX();
        double ry = restaurant.getY();
        Driver selectedDriver = null;
        double shortestDistance = Double.MAX_VALUE;

        for (Driver driver : drivers) {
            if (driver.isAvailable() && driver.getStatus() == DriverStatus.AVAILABLE) {
                double distance = Math.sqrt(Math.pow(driver.getX() - rx, 2) + Math.pow(driver.getY() - ry, 2));
                if (distance < shortestDistance) {
                    shortestDistance = distance;
                    selectedDriver = driver;
                }
            }
        }
        return selectedDriver;
    }
}
