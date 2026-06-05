package server;

import common.*;
import java.io.IOException;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CentralServer {
    private static final int PORT = 12345;
    private final OrderManager orderManager;
    private final LoadBalancer loadBalancer;
    private final DriverAssignmentManager driverAssignmentManager;
    
    private final Map<String, ConnectionHandler> customerConnections;
    private final Map<String, ConnectionHandler> restaurantConnections;
    private final Map<String, ConnectionHandler> driverConnections;
    private final Map<String, ConnectionHandler> adminConnections;

    private final Map<String, Customer> activeCustomers;
    private final Map<String, Restaurant> activeRestaurants;
    private final Map<String, Driver> activeDrivers;

    private final Map<String, Long> lastHeartbeatMap;

    private final ExecutorService connectionAcceptorExecutor;
    private final ExecutorService messageHandlingExecutor;
    private final ExecutorService orderProcessingExecutor;
    private final ExecutorService driverAssignmentExecutor;
    private final ExecutorService statusUpdateExecutor;
    private final ExecutorService heartbeatMonitorExecutor;

    private ServerSocket serverSocket;
    private boolean isRunning;
    private final List<String> systemLogs;

    public CentralServer() {
        this.orderManager = new OrderManager();
        this.loadBalancer = new LoadBalancer();
        this.driverAssignmentManager = new DriverAssignmentManager();
        
        this.customerConnections = new ConcurrentHashMap<>();
        this.restaurantConnections = new ConcurrentHashMap<>();
        this.driverConnections = new ConcurrentHashMap<>();
        this.adminConnections = new ConcurrentHashMap<>();

        this.activeCustomers = new ConcurrentHashMap<>();
        this.activeRestaurants = new ConcurrentHashMap<>();
        this.activeDrivers = new ConcurrentHashMap<>();

        this.lastHeartbeatMap = new ConcurrentHashMap<>();

        this.connectionAcceptorExecutor = Executors.newCachedThreadPool();
        this.messageHandlingExecutor = Executors.newFixedThreadPool(10);
        this.orderProcessingExecutor = Executors.newFixedThreadPool(5);
        this.driverAssignmentExecutor = Executors.newFixedThreadPool(3);
        this.statusUpdateExecutor = Executors.newFixedThreadPool(5);
        this.heartbeatMonitorExecutor = Executors.newSingleThreadExecutor();

        this.isRunning = true;
        this.systemLogs = Collections.synchronizedList(new ArrayList<>());
    }

    public void start() {
        try {
            serverSocket = new ServerSocket(PORT);
            logSystemEvent("Central Server started on port " + PORT);
            printLocalIPs();
            
            startHeartbeatMonitor();
            
            while (isRunning) {
                Socket clientSocket = serverSocket.accept();
                ConnectionHandler handler = new ConnectionHandler(clientSocket, this);
                connectionAcceptorExecutor.execute(handler);
            }
        } catch (IOException exception) {
            logSystemEvent("Server error: " + exception.getMessage());
        }
    }

    private void startHeartbeatMonitor() {
        heartbeatMonitorExecutor.submit(() -> {
            while (isRunning) {
                try {
                    Thread.sleep(5000);
                    long now = System.currentTimeMillis();
                    for (String clientId : new ArrayList<>(lastHeartbeatMap.keySet())) {
                        Long lastTime = lastHeartbeatMap.get(clientId);
                        if (lastTime != null && (now - lastTime > 10000)) {
                            logSystemEvent("Heartbeat Timeout: Node " + clientId + " missed heartbeats for 10 seconds. Disconnecting.");
                            
                            ConnectionHandler handler = customerConnections.get(clientId);
                            if (handler == null) handler = restaurantConnections.get(clientId);
                            if (handler == null) handler = driverConnections.get(clientId);
                            if (handler == null) handler = adminConnections.get(clientId);
                            
                            if (handler != null) {
                                handleDisconnect(handler);
                                handler.closeConnection();
                            } else {
                                lastHeartbeatMap.remove(clientId);
                            }
                        }
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (Exception e) {
                    System.err.println("Heartbeat Monitor Error: " + e.getMessage());
                }
            }
        });
    }

    public void processMessage(ConnectionHandler handler, Message message) {
        messageHandlingExecutor.submit(() -> {
            if (message.getSender() != null) {
                lastHeartbeatMap.put(message.getSender(), System.currentTimeMillis());
            }
            if (message.getType() == MessageType.HEARTBEAT) {
                return;
            }
            switch (message.getType()) {
                case LOGIN:
                    handleRegister(handler, message);
                    break;
                case ORDER_REQUEST:
                    handlePlaceOrder(handler, message);
                    break;
                case ORDER_STATUS_UPDATE:
                    handleOrderStatusUpdate(handler, message);
                    break;
                case DRIVER_ACCEPT:
                    handleDriverAccept(handler, message);
                    break;
                case DISCONNECT:
                    handleDisconnect(handler);
                    break;
                default:
                    break;
            }
        });
    }

    private void handleRegister(ConnectionHandler handler, Message message) {
        Object payload = message.getPayload();
        if (payload instanceof Customer) {
            Customer customer = (Customer) payload;
            handler.setClientId(customer.getId());
            customerConnections.put(customer.getId(), handler);
            activeCustomers.put(customer.getId(), customer);
            logSystemEvent("Customer connected: " + customer.getName());
            sendRestaurantList(handler);
            sendOrderHistory(handler, customer.getId());
        } else if (payload instanceof Restaurant) {
            Restaurant restaurant = (Restaurant) payload;
            handler.setClientId(restaurant.getId());
            restaurantConnections.put(restaurant.getId(), handler);
            activeRestaurants.put(restaurant.getId(), restaurant);
            logSystemEvent("Restaurant connected: " + restaurant.getName());
            broadcastRestaurantList();
        } else if (payload instanceof Driver) {
            Driver driver = (Driver) payload;
            handler.setClientId(driver.getId());
            driverConnections.put(driver.getId(), handler);
            activeDrivers.put(driver.getId(), driver);
            logSystemEvent("Driver connected: " + driver.getName());
        } else if (payload instanceof User) {
            User admin = (User) payload;
            handler.setClientId(admin.getId());
            adminConnections.put(admin.getId(), handler);
            logSystemEvent("Admin Dashboard connected: " + admin.getName());
        }
        broadcastStatsToAdmins();
    }

    private void handlePlaceOrder(ConnectionHandler handler, Message message) {
        orderProcessingExecutor.submit(() -> {
            if (message.getPayload() instanceof Order) {
                Order order = (Order) message.getPayload();
                logSystemEvent("Received new order request " + order.getOrderId() + " from customer: " + order.getCustomer().getName());
                
                Restaurant selected = loadBalancer.selectRestaurant(activeRestaurants.values());
                if (selected != null) {
                    order.setRestaurant(selected);
                    synchronized (selected) {
                        selected.incrementWorkload();
                    }
                    orderManager.addOrder(order);
                    logSystemEvent("Load Balancer assigned order " + order.getOrderId() + " to Restaurant: " + selected.getName() + " (Workload: " + selected.getCurrentWorkload() + ")");
                    
                    ConnectionHandler restaurantHandler = restaurantConnections.get(selected.getId());
                    if (restaurantHandler != null) {
                        sendMessageAsynchronously(restaurantHandler, new Message("SERVER", selected.getId(), MessageType.ORDER_ASSIGNED_RESTAURANT, order));
                    }
                    
                    sendMessageAsynchronously(customerConnections.get(order.getCustomer().getId()), new Message("SERVER", order.getCustomer().getId(), MessageType.ORDER_STATUS_UPDATE, order));
                } else {
                    order.setStatus(OrderStatus.CANCELLED);
                    logSystemEvent("No active restaurants available for order " + order.getOrderId());
                    sendMessageAsynchronously(handler, new Message("SERVER", order.getCustomer().getId(), MessageType.ORDER_STATUS_UPDATE, order));
                }
                broadcastStatsToAdmins();
            }
        });
    }

    private void handleOrderStatusUpdate(ConnectionHandler handler, Message message) {
        if (message.getPayload() instanceof Order) {
            Order orderObj = (Order) message.getPayload();
            Order storedOrder = orderManager.getOrder(orderObj.getOrderId());
            if (storedOrder == null) {
                orderManager.addOrder(orderObj);
                storedOrder = orderObj;
            } else {
                synchronized (storedOrder) {
                    storedOrder.setStatus(orderObj.getStatus());
                    if (orderObj.getDriver() != null) {
                        storedOrder.setDriver(orderObj.getDriver());
                    }
                }
            }

            OrderStatus status = storedOrder.getStatus();
            logSystemEvent("Order " + storedOrder.getOrderId() + " status updated to: " + status);

            if (status == OrderStatus.READY) {
                Restaurant rest = activeRestaurants.get(storedOrder.getRestaurant().getId());
                if (rest != null) {
                    synchronized (rest) {
                        rest.decrementWorkload();
                    }
                }
                logSystemEvent("Order " + storedOrder.getOrderId() + " is ready. Broadcasting to available drivers.");
                broadcastToDrivers(new Message("SERVER", "DRIVERS", MessageType.DRIVER_BROADCAST, storedOrder));
            }

            if (status == OrderStatus.DELIVERED) {
                Driver driver = storedOrder.getDriver();
                if (driver != null) {
                    Driver activeDriver = activeDrivers.get(driver.getId());
                    if (activeDriver != null) {
                        synchronized (activeDriver) {
                            activeDriver.setStatus(DriverStatus.AVAILABLE);
                            activeDriver.setAvailable(true);
                            activeDriver.incrementCompletedDeliveries();
                            activeDriver.addEarnings(storedOrder.getTotalPrice() * 0.15 + 5.0);
                            activeDriver.setCurrentOrderId(null);
                        }
                        storedOrder.setDriver(activeDriver);
                        
                        ConnectionHandler driverHandler = driverConnections.get(activeDriver.getId());
                        if (driverHandler != null) {
                            sendMessageAsynchronously(driverHandler, new Message("SERVER", activeDriver.getId(), MessageType.ORDER_STATUS_UPDATE, storedOrder));
                        }
                    }
                }
            }

            // Stage 9: Use the correct spec-named message type for customer notifications
            MessageType customerNotifType;
            if (status == OrderStatus.READY) {
                customerNotifType = MessageType.ORDER_READY;
            } else if (status == OrderStatus.DELIVERED) {
                customerNotifType = MessageType.DELIVERED;
            } else {
                customerNotifType = MessageType.ORDER_STATUS_UPDATE;
            }
            sendMessageAsynchronously(customerConnections.get(storedOrder.getCustomer().getId()),
                    new Message("SERVER", storedOrder.getCustomer().getId(), customerNotifType, storedOrder));
            
            ConnectionHandler restHandler = restaurantConnections.get(storedOrder.getRestaurant().getId());
            if (restHandler != null) {
                sendMessageAsynchronously(restHandler, new Message("SERVER", storedOrder.getRestaurant().getId(), MessageType.ORDER_STATUS_UPDATE, storedOrder));
            }

            broadcastStatsToAdmins();
        }
    }

    private void handleDriverAccept(ConnectionHandler handler, Message message) {
        driverAssignmentExecutor.submit(() -> {
            String orderId = (String) message.getPayload();
            String driverId = message.getSender();
            
            Order order = orderManager.getOrder(orderId);
            Driver driver = activeDrivers.get(driverId);

            if (order != null && driver != null) {
                synchronized (order) {
                    if (order.getDriver() == null && order.getStatus() == OrderStatus.READY) {
                        logSystemEvent("Synchronization Lock: Driver " + driver.getName() + " successfully claimed order " + orderId);
                        
                        synchronized (driver) {
                            driver.setStatus(DriverStatus.PICKING_UP);
                            driver.setAvailable(false);
                            driver.setCurrentOrderId(orderId);
                        }
                        order.setDriver(driver);
                        order.setStatus(OrderStatus.ACCEPTED);

                        sendMessageAsynchronously(handler, new Message("SERVER", driverId, MessageType.ORDER_ACCEPT, order));
                        
                        // Stage 9: DRIVER_ASSIGNED notifies the customer their driver is on the way
                        sendMessageAsynchronously(customerConnections.get(order.getCustomer().getId()),
                                new Message("SERVER", order.getCustomer().getId(), MessageType.DRIVER_ASSIGNED, order));
                        
                        ConnectionHandler restHandler = restaurantConnections.get(order.getRestaurant().getId());
                        if (restHandler != null) {
                            sendMessageAsynchronously(restHandler, new Message("SERVER", order.getRestaurant().getId(), MessageType.ORDER_STATUS_UPDATE, order));
                        }
                        broadcastStatsToAdmins();
                        return;
                    }
                }
            }
            
            logSystemEvent("Synchronization Conflict: Driver " + (driver != null ? driver.getName() : driverId) + " failed to claim order " + orderId + " (Already accepted/unavailable)");
            sendMessageAsynchronously(handler, new Message("SERVER", driverId, MessageType.DRIVER_ACCEPT_FAILED, orderId));
            broadcastStatsToAdmins();
        });
    }

    public void handleDisconnect(ConnectionHandler handler) {
        String clientId = handler.getClientId();
        if (clientId != null) {
            lastHeartbeatMap.remove(clientId);
            customerConnections.remove(clientId);
            activeCustomers.remove(clientId);

            if (restaurantConnections.containsKey(clientId)) {
                restaurantConnections.remove(clientId);
                activeRestaurants.remove(clientId);
                logSystemEvent("Restaurant disconnected: " + clientId);
                broadcastRestaurantList();
            } else if (driverConnections.containsKey(clientId)) {
                driverConnections.remove(clientId);
                activeDrivers.remove(clientId);
                logSystemEvent("Driver disconnected: " + clientId);
            } else if (adminConnections.containsKey(clientId)) {
                adminConnections.remove(clientId);
                logSystemEvent("Admin disconnected: " + clientId);
            } else {
                logSystemEvent("Customer disconnected: " + clientId);
            }
        }
        broadcastStatsToAdmins();
    }

    private void sendRestaurantList(ConnectionHandler handler) {
        sendMessageAsynchronously(handler, new Message("SERVER", handler.getClientId(), MessageType.RESTAURANT_LIST, new ArrayList<>(activeRestaurants.values())));
    }

    private void sendOrderHistory(ConnectionHandler handler, String customerId) {
        List<Order> history = new ArrayList<>();
        for (Order order : orderManager.getAllOrders()) {
            if (order.getCustomer() != null && customerId.equals(order.getCustomer().getId())) {
                history.add(order);
            }
        }
        sendMessageAsynchronously(handler, new Message("SERVER", customerId, MessageType.ORDER_HISTORY, history));
    }

    private void broadcastRestaurantList() {
        Message message = new Message("SERVER", "ALL_CUSTOMERS", MessageType.RESTAURANT_LIST, new ArrayList<>(activeRestaurants.values()));
        for (ConnectionHandler customer : customerConnections.values()) {
            sendMessageAsynchronously(customer, message);
        }
    }

    private void broadcastToDrivers(Message message) {
        for (ConnectionHandler driver : driverConnections.values()) {
            sendMessageAsynchronously(driver, message);
        }
    }

    private void sendMessageAsynchronously(ConnectionHandler recipient, Message message) {
        if (recipient != null) {
            statusUpdateExecutor.submit(() -> recipient.sendMessage(message));
        }
    }

    private void broadcastStatsToAdmins() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalOrders", orderManager.getAllOrders().size());
        stats.put("activeOrders", orderManager.getActiveOrderCount());
        stats.put("completedOrders", orderManager.getCompletedOrderCount());
        stats.put("connectedDrivers", activeDrivers.size());
        stats.put("connectedRestaurants", activeRestaurants.size());
        stats.put("connectedCustomers", activeCustomers.size());
        stats.put("logs", new ArrayList<>(systemLogs));

        List<Map<String, Object>> nodes = new ArrayList<>();
        for (Customer c : activeCustomers.values()) {
            nodes.add(createNodeMap(c.getId(), "Customer", c.getName(), "ONLINE"));
        }
        for (Restaurant r : activeRestaurants.values()) {
            nodes.add(createNodeMap(r.getId(), "Restaurant", r.getName(), "ONLINE (Workload: " + r.getCurrentWorkload() + ")"));
        }
        for (Driver d : activeDrivers.values()) {
            nodes.add(createNodeMap(d.getId(), "Driver", d.getName(), d.getStatus().toString()));
        }
        stats.put("nodes", nodes);

        Message updateMessage = new Message("SERVER", "ADMINS", MessageType.ADMIN_STATS_UPDATE, stats);
        for (ConnectionHandler admin : adminConnections.values()) {
            sendMessageAsynchronously(admin, updateMessage);
        }
    }

    private Map<String, Object> createNodeMap(String id, String type, String name, String status) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", id);
        map.put("type", type);
        map.put("name", name);
        map.put("status", status);
        return map;
    }

    private void logSystemEvent(String event) {
        systemLogs.add("[" + new java.util.Date() + "] " + event);
        System.out.println(event);
        broadcastStatsToAdmins();
    }

    private void printLocalIPs() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            logSystemEvent("--- Central Server IP Addresses (for other laptops to connect) ---");
            boolean found = false;
            while (interfaces.hasMoreElements()) {
                NetworkInterface networkInterface = interfaces.nextElement();
                if (networkInterface.isLoopback() || !networkInterface.isUp()) {
                    continue;
                }
                Enumeration<InetAddress> addresses = networkInterface.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress address = addresses.nextElement();
                    if (address instanceof java.net.Inet4Address) {
                        logSystemEvent("IP Address: " + address.getHostAddress());
                        found = true;
                    }
                }
            }
            if (!found) {
                logSystemEvent("IP Address: " + InetAddress.getLocalHost().getHostAddress());
            }
            logSystemEvent("-----------------------------------------------------------------");
        } catch (Exception e) {
            logSystemEvent("Could not determine local IP addresses: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        new CentralServer().start();
    }
}
