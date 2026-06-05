package customer;

import common.*;
import java.awt.*;
import java.awt.event.*;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

public class CustomerNode extends JFrame {
    private static String SERVER_HOST = "localhost";
    private static final int SERVER_PORT = 12345;

    private Socket socket;
    private ObjectOutputStream outputStream;
    private ObjectInputStream inputStream;
    private Customer customerProfile;
    private List<Restaurant> availableRestaurants;
    private Order activeOrder;
    private final List<Order> orderHistory = new ArrayList<>();
    private DefaultTableModel historyTableModel;
    private JPanel historyPanel;
    private OrderHistoryGraphPanel graphPanel;

    private CardLayout cardLayout;
    private JPanel mainContainer;

    private JTextField nameField;
    private JTextField phoneField;
    private JTextField addressField;

    private JPanel restaurantGridPanel;
    private JPanel menuPanel;
    private JLabel selectedRestaurantLabel;
    private JPanel menuItemsGridPanel;
    private Restaurant selectedRestaurant;
    private final List<FoodItem> cartItems = new ArrayList<>();
    private JLabel cartTotalLabel;

    private JPanel trackingPanel;
    private JLabel trackingStatusLabel;
    private JProgressBar trackingProgress;
    private JTextArea trackingLogs;
    private JButton backToDashButton;

    public CustomerNode() {
        this.availableRestaurants = new ArrayList<>();
        initializeWindow();
        initializeScreens();
    }

    private void initializeWindow() {
        setTitle("MealSync - Customer Dashboard");
        setSize(900, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        getContentPane().setBackground(new Color(30, 30, 36));

        cardLayout = new CardLayout();
        mainContainer = new JPanel(cardLayout);
        mainContainer.setBackground(new Color(30, 30, 36));
        add(mainContainer);
    }

    private void initializeScreens() {
        mainContainer.add(createLoginScreen(), "LOGIN");
        mainContainer.add(createDashboardScreen(), "DASHBOARD");
        mainContainer.add(createMenuScreen(), "MENU");
        mainContainer.add(createTrackingScreen(), "TRACKING");
        mainContainer.add(createHistoryScreen(), "HISTORY");
        cardLayout.show(mainContainer, "LOGIN");
    }

    private JPanel createLoginScreen() {
        JPanel loginPanel = new JPanel(new GridBagLayout());
        loginPanel.setBackground(new Color(30, 30, 36));
        loginPanel.setBorder(new EmptyBorder(20, 20, 20, 20));

        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.setBackground(new Color(42, 42, 53));
        formPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(124, 93, 250), 2, true),
            new EmptyBorder(30, 40, 30, 40)
        ));

        JLabel titleLabel = new JLabel("MealSync");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 28));
        titleLabel.setForeground(new Color(124, 93, 250));
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitleLabel = new JLabel("Premium Delivery System");
        subtitleLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        subtitleLabel.setForeground(new Color(150, 150, 160));
        subtitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        nameField = createStyledTextField("Your Name");
        phoneField = createStyledTextField("Phone Number");
        addressField = createStyledTextField("Delivery Address");

        JButton loginButton = createStyledButton("Sign In", new Color(124, 93, 250));
        JButton guestButton = createStyledButton("Guest Mode", new Color(16, 185, 129));

        loginButton.addActionListener(e -> attemptLogin(false));
        guestButton.addActionListener(e -> attemptLogin(true));

        formPanel.add(titleLabel);
        formPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        formPanel.add(subtitleLabel);
        formPanel.add(Box.createRigidArea(new Dimension(0, 30)));
        formPanel.add(createFieldPanel("Name", nameField));
        formPanel.add(Box.createRigidArea(new Dimension(0, 15)));
        formPanel.add(createFieldPanel("Phone", phoneField));
        formPanel.add(Box.createRigidArea(new Dimension(0, 15)));
        formPanel.add(createFieldPanel("Address", addressField));
        formPanel.add(Box.createRigidArea(new Dimension(0, 25)));
        formPanel.add(loginButton);
        formPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        formPanel.add(guestButton);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        loginPanel.add(formPanel, gbc);

        return loginPanel;
    }

    private JPanel createFieldPanel(String labelText, JTextField field) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(new Color(42, 42, 53));
        panel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel label = new JLabel(labelText);
        label.setFont(new Font("Segoe UI", Font.BOLD, 12));
        label.setForeground(new Color(200, 200, 210));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);

        panel.add(label);
        panel.add(Box.createRigidArea(new Dimension(0, 5)));
        panel.add(field);
        return panel;
    }

    private JTextField createStyledTextField(String placeholder) {
        JTextField field = new JTextField(20);
        field.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        field.setBackground(new Color(30, 30, 36));
        field.setForeground(Color.WHITE);
        field.setCaretColor(Color.WHITE);
        field.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(60, 60, 75), 1, true),
            BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));
        field.setMaximumSize(new Dimension(300, 40));
        field.setAlignmentX(Component.CENTER_ALIGNMENT);
        return field;
    }

    private JButton createStyledButton(String text, Color background) {
        JButton button = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2d.setColor(getBackground());
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2d.setColor(getForeground());
                FontMetrics fm = g2d.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(getText())) / 2;
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g2d.drawString(getText(), x, y);
                g2d.dispose();
            }
        };
        button.setFont(new Font("Segoe UI", Font.BOLD, 14));
        button.setBackground(background);
        button.setForeground(Color.WHITE);
        button.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setMaximumSize(new Dimension(300, 40));
        button.setAlignmentX(Component.CENTER_ALIGNMENT);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return button;
    }

    private JPanel createDashboardScreen() {
        JPanel dashboardPanel = new JPanel(new BorderLayout());
        dashboardPanel.setBackground(new Color(30, 30, 36));

        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(new Color(42, 42, 53));
        headerPanel.setBorder(new EmptyBorder(15, 20, 15, 20));

        JLabel title = new JLabel("MealSync Restaurants");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(Color.WHITE);
        headerPanel.add(title, BorderLayout.WEST);

        JPanel rightHeaderPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightHeaderPanel.setBackground(new Color(42, 42, 53));

        JButton historyButton = createStyledButton("Order History", new Color(124, 93, 250));
        historyButton.addActionListener(e -> showHistoryScreen());
        rightHeaderPanel.add(historyButton);

        headerPanel.add(rightHeaderPanel, BorderLayout.EAST);

        restaurantGridPanel = new JPanel(new GridLayout(0, 2, 20, 20));
        restaurantGridPanel.setBackground(new Color(30, 30, 36));
        restaurantGridPanel.setBorder(new EmptyBorder(20, 20, 20, 20));

        JScrollPane scrollPane = new JScrollPane(restaurantGridPanel);
        scrollPane.setBorder(null);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.setBackground(new Color(30, 30, 36));

        dashboardPanel.add(headerPanel, BorderLayout.NORTH);
        dashboardPanel.add(scrollPane, BorderLayout.CENTER);
        return dashboardPanel;
    }

    private JPanel createMenuScreen() {
        menuPanel = new JPanel(new BorderLayout());
        menuPanel.setBackground(new Color(30, 30, 36));

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(new Color(42, 42, 53));
        topBar.setBorder(new EmptyBorder(15, 20, 15, 20));

        selectedRestaurantLabel = new JLabel("Menu");
        selectedRestaurantLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        selectedRestaurantLabel.setForeground(Color.WHITE);

        JButton backButton = createStyledButton("Back", new Color(60, 60, 75));
        backButton.setMaximumSize(new Dimension(80, 35));
        backButton.addActionListener(e -> {
            cartItems.clear();
            cardLayout.show(mainContainer, "DASHBOARD");
        });

        topBar.add(selectedRestaurantLabel, BorderLayout.WEST);
        topBar.add(backButton, BorderLayout.EAST);

        menuItemsGridPanel = new JPanel(new GridLayout(0, 1, 10, 10));
        menuItemsGridPanel.setBackground(new Color(30, 30, 36));
        menuItemsGridPanel.setBorder(new EmptyBorder(20, 20, 20, 20));

        JScrollPane menuScroll = new JScrollPane(menuItemsGridPanel);
        menuScroll.setBorder(null);

        JPanel cartPanel = new JPanel(new BorderLayout());
        cartPanel.setBackground(new Color(42, 42, 53));
        cartPanel.setBorder(new EmptyBorder(15, 20, 15, 20));
        cartPanel.setPreferredSize(new Dimension(900, 80));

        cartTotalLabel = new JLabel("Cart Total: $0.00");
        cartTotalLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        cartTotalLabel.setForeground(new Color(16, 185, 129));

        JButton checkoutButton = createStyledButton("Place Order", new Color(124, 93, 250));
        checkoutButton.addActionListener(e -> placeOrder());

        cartPanel.add(cartTotalLabel, BorderLayout.WEST);
        cartPanel.add(checkoutButton, BorderLayout.EAST);

        menuPanel.add(topBar, BorderLayout.NORTH);
        menuPanel.add(menuScroll, BorderLayout.CENTER);
        menuPanel.add(cartPanel, BorderLayout.SOUTH);

        return menuPanel;
    }

    private JPanel createTrackingScreen() {
        trackingPanel = new JPanel(new BorderLayout());
        trackingPanel.setBackground(new Color(30, 30, 36));

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(new Color(42, 42, 53));
        topBar.setBorder(new EmptyBorder(15, 20, 15, 20));

        JLabel title = new JLabel("Track Order");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(Color.WHITE);
        topBar.add(title, BorderLayout.WEST);

        JPanel centerPanel = new JPanel();
        centerPanel.setLayout(new BoxLayout(centerPanel, BoxLayout.Y_AXIS));
        centerPanel.setBackground(new Color(30, 30, 36));
        centerPanel.setBorder(new EmptyBorder(30, 40, 30, 40));

        trackingStatusLabel = new JLabel("Connecting...");
        trackingStatusLabel.setFont(new Font("Segoe UI", Font.BOLD, 24));
        trackingStatusLabel.setForeground(new Color(124, 93, 250));
        trackingStatusLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        trackingProgress = new JProgressBar(0, 100);
        trackingProgress.setValue(0);
        trackingProgress.setForeground(new Color(16, 185, 129));
        trackingProgress.setBackground(new Color(60, 60, 75));
        trackingProgress.setStringPainted(true);
        trackingProgress.setFont(new Font("Segoe UI", Font.BOLD, 12));
        trackingProgress.setMaximumSize(new Dimension(600, 25));
        trackingProgress.setAlignmentX(Component.CENTER_ALIGNMENT);

        trackingLogs = new JTextArea(10, 40);
        trackingLogs.setEditable(false);
        trackingLogs.setBackground(new Color(42, 42, 53));
        trackingLogs.setForeground(new Color(200, 200, 210));
        trackingLogs.setFont(new Font("Consolas", Font.PLAIN, 12));
        trackingLogs.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(60, 60, 75)),
            BorderFactory.createEmptyBorder(10, 10, 10, 10)
        ));

        JScrollPane logScroll = new JScrollPane(trackingLogs);
        logScroll.setMaximumSize(new Dimension(600, 200));
        logScroll.setAlignmentX(Component.CENTER_ALIGNMENT);

        backToDashButton = createStyledButton("Return to Dashboard", new Color(16, 185, 129));
        backToDashButton.setEnabled(false);
        backToDashButton.addActionListener(e -> {
            cartItems.clear();
            activeOrder = null;
            cardLayout.show(mainContainer, "DASHBOARD");
        });

        centerPanel.add(trackingStatusLabel);
        centerPanel.add(Box.createRigidArea(new Dimension(0, 20)));
        centerPanel.add(trackingProgress);
        centerPanel.add(Box.createRigidArea(new Dimension(0, 30)));
        centerPanel.add(logScroll);
        centerPanel.add(Box.createRigidArea(new Dimension(0, 30)));
        centerPanel.add(backToDashButton);

        trackingPanel.add(topBar, BorderLayout.NORTH);
        trackingPanel.add(centerPanel, BorderLayout.CENTER);

        return trackingPanel;
    }

    private void attemptLogin(boolean isGuest) {
        String name = isGuest ? "Guest_" + (int)(Math.random() * 1000) : nameField.getText().trim();
        String phone = isGuest ? "0300-1234567" : phoneField.getText().trim();
        String address = isGuest ? "Sector H-12, Islamabad" : addressField.getText().trim();

        if (name.isEmpty() || phone.isEmpty() || address.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please fill out all fields.");
            return;
        }

        String id = "CUST_" + UUID.randomUUID().toString().substring(0, 5).toUpperCase();
        customerProfile = new Customer(id, name, "cust_" + id.toLowerCase() + "@mealsync.com", address, phone);

        new Thread(() -> {
            try {
                socket = new Socket(SERVER_HOST, SERVER_PORT);
                outputStream = new ObjectOutputStream(socket.getOutputStream());
                outputStream.flush();
                inputStream = new ObjectInputStream(socket.getInputStream());

                sendMessage(new Message(customerProfile.getId(), "SERVER", MessageType.LOGIN, customerProfile));
                
                startHeartbeatThread();
                
                SwingUtilities.invokeLater(() -> cardLayout.show(mainContainer, "DASHBOARD"));
                listenForMessages();
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Could not connect to server: " + ex.getMessage()));
            }
        }).start();
    }

    private void startHeartbeatThread() {
        new Thread(() -> {
            try {
                while (socket != null && !socket.isClosed()) {
                    Thread.sleep(3000);
                    sendMessage(new Message(customerProfile.getId(), "SERVER", MessageType.HEARTBEAT, null));
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (Exception e) {
                // Ignore socket closed
            }
        }, "Heartbeat-Thread").start();
    }

    private void listenForMessages() {
        try {
            while (true) {
                Object obj = inputStream.readObject();
                if (obj instanceof Message) {
                    Message msg = (Message) obj;
                    if (msg.getType() == MessageType.RESTAURANT_LIST) {
                        List<?> list = (List<?>) msg.getPayload();
                        availableRestaurants.clear();
                        for (Object o : list) {
                            if (o instanceof Restaurant) {
                                availableRestaurants.add((Restaurant) o);
                            }
                        }
                        SwingUtilities.invokeLater(this::updateRestaurantGrid);
                    } else if (msg.getType() == MessageType.ORDER_HISTORY) {
                        List<?> list = (List<?>) msg.getPayload();
                        synchronized (orderHistory) {
                            orderHistory.clear();
                            for (Object o : list) {
                                if (o instanceof Order) {
                                    orderHistory.add((Order) o);
                                }
                            }
                        }
                    } else if (msg.getType() == MessageType.ORDER_STATUS_UPDATE
                            || msg.getType() == MessageType.ORDER_READY
                            || msg.getType() == MessageType.DRIVER_ASSIGNED
                            || msg.getType() == MessageType.DELIVERED) {
                        Order updatedOrder = (Order) msg.getPayload();
                        updateOrderInHistory(updatedOrder);
                        SwingUtilities.invokeLater(() -> updateOrderTracking(updatedOrder));
                    }
                }
            }
        } catch (Exception ex) {
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Disconnected from server."));
        }
    }

    private void updateRestaurantGrid() {
        restaurantGridPanel.removeAll();
        for (Restaurant rest : availableRestaurants) {
            JPanel card = new JPanel(new BorderLayout());
            card.setBackground(new Color(42, 42, 53));
            card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(60, 60, 75), 1, true),
                BorderFactory.createEmptyBorder(15, 15, 15, 15)
            ));

            JPanel textPanel = new JPanel();
            textPanel.setLayout(new BoxLayout(textPanel, BoxLayout.Y_AXIS));
            textPanel.setBackground(new Color(42, 42, 53));

            JLabel nameLabel = new JLabel(rest.getName());
            nameLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
            nameLabel.setForeground(Color.WHITE);

            JLabel cuisineLabel = new JLabel("Cuisine: " + rest.getCuisineType());
            cuisineLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            cuisineLabel.setForeground(new Color(170, 170, 180));

            JLabel loadLabel = new JLabel("Workload: " + rest.getCurrentWorkload() + " active orders");
            loadLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
            loadLabel.setForeground(new Color(250, 180, 93));

            int estTime = rest.getCurrentWorkload() * 3 + 12;
            JLabel timeLabel = new JLabel("Est. Prep: " + estTime + " mins");
            timeLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            timeLabel.setForeground(new Color(150, 150, 160));

            textPanel.add(nameLabel);
            textPanel.add(Box.createRigidArea(new Dimension(0, 5)));
            textPanel.add(cuisineLabel);
            textPanel.add(Box.createRigidArea(new Dimension(0, 5)));
            textPanel.add(loadLabel);
            textPanel.add(Box.createRigidArea(new Dimension(0, 5)));
            textPanel.add(timeLabel);

            JButton viewMenuButton = createStyledButton("Order", new Color(124, 93, 250));
            viewMenuButton.setMaximumSize(new Dimension(100, 35));
            viewMenuButton.addActionListener(e -> showMenu(rest));

            card.add(textPanel, BorderLayout.CENTER);
            card.add(viewMenuButton, BorderLayout.EAST);
            restaurantGridPanel.add(card);
        }
        restaurantGridPanel.revalidate();
        restaurantGridPanel.repaint();
    }

    private void showMenu(Restaurant rest) {
        selectedRestaurant = rest;
        selectedRestaurantLabel.setText(rest.getName() + " Menu");
        cartItems.clear();
        updateCartTotal();

        menuItemsGridPanel.removeAll();
        for (FoodItem item : rest.getMenu()) {
            JPanel itemRow = new JPanel(new BorderLayout());
            itemRow.setBackground(new Color(42, 42, 53));
            itemRow.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(60, 60, 75), 1, true),
                BorderFactory.createEmptyBorder(10, 15, 10, 15)
            ));

            JPanel textPanel = new JPanel();
            textPanel.setLayout(new BoxLayout(textPanel, BoxLayout.Y_AXIS));
            textPanel.setBackground(new Color(42, 42, 53));

            JLabel name = new JLabel(item.getName());
            name.setFont(new Font("Segoe UI", Font.BOLD, 15));
            name.setForeground(Color.WHITE);

            JLabel details = new JLabel("Category: " + item.getCategory() + " | Prep: " + item.getPreparationTimeSeconds() + "s");
            details.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            details.setForeground(new Color(150, 150, 160));

            textPanel.add(name);
            textPanel.add(details);

            JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            actionPanel.setBackground(new Color(42, 42, 53));

            JLabel priceLabel = new JLabel("$" + String.format("%.2f", item.getPrice()));
            priceLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
            priceLabel.setForeground(new Color(16, 185, 129));

            JButton addButton = createStyledButton("Add", new Color(16, 185, 129));
            addButton.setPreferredSize(new Dimension(70, 30));
            addButton.addActionListener(e -> {
                cartItems.add(item);
                updateCartTotal();
            });

            actionPanel.add(priceLabel);
            actionPanel.add(Box.createRigidArea(new Dimension(10, 0)));
            actionPanel.add(addButton);

            itemRow.add(textPanel, BorderLayout.CENTER);
            itemRow.add(actionPanel, BorderLayout.EAST);
            menuItemsGridPanel.add(itemRow);
        }

        menuItemsGridPanel.revalidate();
        menuItemsGridPanel.repaint();
        cardLayout.show(mainContainer, "MENU");
    }

    private void updateCartTotal() {
        double total = 0.0;
        for (FoodItem item : cartItems) {
            total += item.getPrice();
        }
        cartTotalLabel.setText("Cart Items: " + cartItems.size() + " | Total: $" + String.format("%.2f", total));
    }

    private void placeOrder() {
        if (cartItems.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Your cart is empty!");
            return;
        }

        double total = 0.0;
        for (FoodItem item : cartItems) {
            total += item.getPrice();
        }

        String orderId = "ORD_" + UUID.randomUUID().toString().substring(0, 5).toUpperCase();
        activeOrder = new Order(orderId, customerProfile, selectedRestaurant, new ArrayList<>(cartItems), total);

        trackingStatusLabel.setText("Placing Order...");
        trackingProgress.setValue(5);
        trackingLogs.setText("");
        logTrackingEvent("Order Placed: ID " + orderId + " - Total: $" + String.format("%.2f", total));
        backToDashButton.setEnabled(false);

        sendMessage(new Message(customerProfile.getId(), "SERVER", MessageType.ORDER_REQUEST, activeOrder));
        cardLayout.show(mainContainer, "TRACKING");
    }

    private void updateOrderTracking(Order updatedOrder) {
        if (activeOrder == null || !activeOrder.getOrderId().equals(updatedOrder.getOrderId())) {
            return;
        }
        activeOrder = updatedOrder;
        OrderStatus status = updatedOrder.getStatus();

        String statusString = "Order Update";
        int progress = 0;
        Color statusColor = new Color(124, 93, 250);

        switch (status) {
            case CREATED:
                statusString = "Order Received & Accepted";
                progress = 20;
                logTrackingEvent("Server accepted order. Load Balancer matched to: " + updatedOrder.getRestaurant().getName());
                break;
            case PREPARING:
                statusString = "Kitchen preparing food...";
                progress = 40;
                logTrackingEvent("Restaurant has started parallel kitchen preparation.");
                break;
            case READY:
                statusString = "Order is ready for pickup!";
                progress = 60;
                logTrackingEvent("Food preparation complete. Broadcasted to nearby drivers.");
                break;
            case ACCEPTED:
                statusString = "Driver Assigned";
                progress = 75;
                if (updatedOrder.getDriver() != null) {
                    logTrackingEvent("Driver " + updatedOrder.getDriver().getName() + " matched (Workload claim succeeded).");
                }
                break;
            case PICKED_UP:
                statusString = "Picked up. Delivering soon!";
                progress = 85;
                logTrackingEvent("Driver collected the package from restaurant kitchen.");
                break;
            case OUT_FOR_DELIVERY:
                statusString = "Out for Delivery";
                progress = 90;
                logTrackingEvent("Driver is currently driving to your location: " + customerProfile.getDeliveryAddress());
                break;
            case DELIVERED:
                statusString = "Delivered!";
                progress = 100;
                statusColor = new Color(16, 185, 129);
                logTrackingEvent("Delivery completed. Thank you for using MealSync!");
                backToDashButton.setEnabled(true);
                break;
            case CANCELLED:
                statusString = "Order Cancelled";
                progress = 0;
                statusColor = new Color(239, 68, 68);
                logTrackingEvent("Order has been cancelled by server.");
                backToDashButton.setEnabled(true);
                break;
        }

        trackingStatusLabel.setText(statusString);
        trackingStatusLabel.setForeground(statusColor);
        trackingProgress.setValue(progress);
    }

    private void logTrackingEvent(String event) {
        trackingLogs.append("[" + new java.text.SimpleDateFormat("HH:mm:ss").format(new java.util.Date()) + "] " + event + "\n");
    }

    private void sendMessage(Message message) {
        try {
            synchronized (outputStream) {
                outputStream.writeObject(message);
                outputStream.flush();
                outputStream.reset(); // clear OOS object cache
            }
        } catch (Exception ex) {
            System.err.println("Failed to send message: " + ex.getMessage());
        }
    }

    private void updateOrderInHistory(Order updatedOrder) {
        synchronized (orderHistory) {
            boolean found = false;
            for (int i = 0; i < orderHistory.size(); i++) {
                if (orderHistory.get(i).getOrderId().equals(updatedOrder.getOrderId())) {
                    orderHistory.set(i, updatedOrder);
                    found = true;
                    break;
                }
            }
            if (!found) {
                orderHistory.add(updatedOrder);
            }
        }
    }

    private JPanel createHistoryScreen() {
        historyPanel = new JPanel(new BorderLayout());
        historyPanel.setBackground(new Color(30, 30, 36));

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(new Color(42, 42, 53));
        topBar.setBorder(new EmptyBorder(15, 20, 15, 20));

        JLabel title = new JLabel("Your Order History");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(Color.WHITE);

        JButton backButton = createStyledButton("Back", new Color(60, 60, 75));
        backButton.setMaximumSize(new Dimension(80, 35));
        backButton.addActionListener(e -> cardLayout.show(mainContainer, "DASHBOARD"));

        topBar.add(title, BorderLayout.WEST);
        topBar.add(backButton, BorderLayout.EAST);

        historyTableModel = new DefaultTableModel(new String[]{"Order ID", "Restaurant", "Items", "Price", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        JTable table = new JTable(historyTableModel);
        table.setBackground(new Color(42, 42, 53));
        table.setForeground(Color.WHITE);
        table.setGridColor(new Color(60, 60, 75));
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setRowHeight(30);
        table.getTableHeader().setBackground(new Color(60, 60, 75));
        table.getTableHeader().setForeground(Color.WHITE);
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 13));

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(60, 60, 75)));

        JPanel tableContainer = new JPanel(new BorderLayout());
        tableContainer.setBackground(new Color(30, 30, 36));
        tableContainer.setBorder(new EmptyBorder(20, 20, 20, 20));
        tableContainer.add(scroll, BorderLayout.CENTER);

        graphPanel = new OrderHistoryGraphPanel();

        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, tableContainer, graphPanel);
        splitPane.setDividerLocation(250);
        splitPane.setResizeWeight(0.5);
        splitPane.setDividerSize(6);
        splitPane.setBorder(null);
        splitPane.setBackground(new Color(30, 30, 36));

        historyPanel.add(topBar, BorderLayout.NORTH);
        historyPanel.add(splitPane, BorderLayout.CENTER);

        return historyPanel;
    }

    private void showHistoryScreen() {
        historyTableModel.setRowCount(0);
        List<Order> sortedHistory;
        synchronized (orderHistory) {
            sortedHistory = new ArrayList<>(orderHistory);
        }
        for (Order order : sortedHistory) {
            StringBuilder itemsText = new StringBuilder();
            for (FoodItem item : order.getItems()) {
                itemsText.append(item.getName()).append(", ");
            }
            if (itemsText.length() > 0) {
                itemsText.setLength(itemsText.length() - 2);
            }
            historyTableModel.addRow(new Object[]{
                order.getOrderId(),
                order.getRestaurant() != null ? order.getRestaurant().getName() : "Unknown",
                itemsText.toString(),
                "$" + String.format("%.2f", order.getTotalPrice()),
                order.getStatus().toString()
            });
        }
        graphPanel.setOrders(sortedHistory);
        cardLayout.show(mainContainer, "HISTORY");
    }

    public static void main(String[] args) {
        if (args.length > 0) {
            SERVER_HOST = args[0];
        } else {
            String hostInput = (String) JOptionPane.showInputDialog(
                null,
                "Enter Central Server IP Address:",
                "Server Connection Setup",
                JOptionPane.QUESTION_MESSAGE,
                null,
                null,
                "localhost"
            );
            if (hostInput == null) {
                System.exit(0);
            }
            hostInput = hostInput.trim();
            if (!hostInput.isEmpty()) {
                SERVER_HOST = hostInput;
            }
        }
        SwingUtilities.invokeLater(() -> new CustomerNode().setVisible(true));
    }
}
