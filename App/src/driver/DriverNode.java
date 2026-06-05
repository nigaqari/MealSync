package driver;

import common.*;
import java.awt.*;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

public class DriverNode extends JFrame {
    private static String SERVER_HOST = "localhost";
    private static final int SERVER_PORT = 12345;

    private Socket socket;
    private ObjectOutputStream outputStream;
    private ObjectInputStream inputStream;

    private Driver driverProfile;
    private Order currentOrder;
    private final List<Order> availableOrders = new ArrayList<>();
    
    private JLabel statusLabel;
    private JLabel earningsLabel;
    private JLabel deliveriesLabel;
    private JCheckBox onlineCheckBox;

    private DefaultTableModel availableOrdersModel;
    private JPanel activeOrderPanel;
    private JLabel activeOrderIdLabel;
    private JLabel activeRestaurantLabel;
    private JLabel activeCustomerLabel;
    private JLabel activeStatusLabel;
    
    private JButton actionButton;
    private int deliveryStep = 0; // 0: Claimed, 1: Driving to Restaurant, 2: Picked Up, 3: Delivered

    public DriverNode() {
        if (!setupProfile()) {
            System.exit(0);
        }
        initializeWindow();
        initializeUI();
        toggleConnection(true);
    }

    private boolean setupProfile() {
        String name = JOptionPane.showInputDialog(null, "Enter Driver Name:", "MealSync Driver Setup", JOptionPane.QUESTION_MESSAGE);
        if (name == null || name.trim().isEmpty()) {
            return false;
        }

        String id = "DRV_" + UUID.randomUUID().toString().substring(0, 5).toUpperCase();
        double x = (Math.random() * 100) - 50;
        double y = (Math.random() * 100) - 50;

        driverProfile = new Driver(id, name.trim(), id.toLowerCase() + "@mealsync.com", x, y);
        return true;
    }

    private void initializeWindow() {
        setTitle("MealSync Driver Dashboard - " + driverProfile.getName());
        setSize(950, 550);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        getContentPane().setBackground(new Color(30, 30, 36));
    }

    private void initializeUI() {
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(new Color(30, 30, 36));

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(new Color(42, 42, 53));
        topBar.setBorder(new EmptyBorder(15, 20, 15, 20));

        JPanel driverInfo = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 0));
        driverInfo.setBackground(new Color(42, 42, 53));
        
        JLabel nameLabel = new JLabel(driverProfile.getName());
        nameLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        nameLabel.setForeground(Color.WHITE);
        
        onlineCheckBox = new JCheckBox("Go Online", true);
        onlineCheckBox.setFont(new Font("Segoe UI", Font.BOLD, 13));
        onlineCheckBox.setForeground(new Color(16, 185, 129));
        onlineCheckBox.setBackground(new Color(42, 42, 53));
        onlineCheckBox.setFocusPainted(false);
        onlineCheckBox.addActionListener(e -> toggleConnection(onlineCheckBox.isSelected()));

        driverInfo.add(nameLabel);
        driverInfo.add(onlineCheckBox);
        topBar.add(driverInfo, BorderLayout.WEST);

        JPanel metricsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 30, 0));
        metricsPanel.setBackground(new Color(42, 42, 53));

        statusLabel = createMetricLabel("OFFLINE", "Status", new Color(150, 150, 160));
        earningsLabel = createMetricLabel("$0.00", "Total Earnings", new Color(16, 185, 129));
        deliveriesLabel = createMetricLabel("0", "Deliveries", new Color(124, 93, 250));

        metricsPanel.add(statusLabel);
        metricsPanel.add(earningsLabel);
        metricsPanel.add(deliveriesLabel);
        topBar.add(metricsPanel, BorderLayout.EAST);

        mainPanel.add(topBar, BorderLayout.NORTH);

        JPanel contentPanel = new JPanel(new GridLayout(1, 2, 20, 0));
        contentPanel.setBackground(new Color(30, 30, 36));
        contentPanel.setBorder(new EmptyBorder(20, 20, 20, 20));

        JPanel leftPanel = new JPanel(new BorderLayout());
        leftPanel.setBackground(new Color(30, 30, 36));

        JLabel listHeader = new JLabel("Available Delivery Offers");
        listHeader.setFont(new Font("Segoe UI", Font.BOLD, 16));
        listHeader.setForeground(Color.WHITE);
        listHeader.setBorder(new EmptyBorder(0, 0, 10, 0));
        leftPanel.add(listHeader, BorderLayout.NORTH);

        availableOrdersModel = new DefaultTableModel(new String[]{"Order ID", "Restaurant", "Items", "Earnings", "Actions"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        JTable offersTable = new JTable(availableOrdersModel);
        offersTable.setBackground(new Color(42, 42, 53));
        offersTable.setForeground(Color.WHITE);
        offersTable.setGridColor(new Color(60, 60, 75));
        offersTable.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        offersTable.setRowHeight(30);
        offersTable.getTableHeader().setBackground(new Color(60, 60, 75));
        offersTable.getTableHeader().setForeground(Color.WHITE);
        offersTable.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 13));

        JScrollPane scroll = new JScrollPane(offersTable);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(60, 60, 75)));
        leftPanel.add(scroll, BorderLayout.CENTER);

        JButton claimButton = createStyledButton("Claim Selected Order", new Color(124, 93, 250));
        claimButton.addActionListener(e -> {
            int selectedRow = offersTable.getSelectedRow();
            if (selectedRow != -1) {
                String orderId = (String) availableOrdersModel.getValueAt(selectedRow, 0);
                attemptToClaimOrder(orderId);
            } else {
                JOptionPane.showMessageDialog(this, "Please select an offer from the table first.");
            }
        });

        JPanel leftActionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        leftActionPanel.setBackground(new Color(30, 30, 36));
        leftActionPanel.add(claimButton);
        leftPanel.add(leftActionPanel, BorderLayout.SOUTH);

        contentPanel.add(leftPanel);

        activeOrderPanel = new JPanel();
        activeOrderPanel.setLayout(new BoxLayout(activeOrderPanel, BoxLayout.Y_AXIS));
        activeOrderPanel.setBackground(new Color(42, 42, 53));
        activeOrderPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(60, 60, 75), 1, true),
            new EmptyBorder(25, 25, 25, 25)
        ));

        JLabel activeHeader = new JLabel("Current Delivery Task");
        activeHeader.setFont(new Font("Segoe UI", Font.BOLD, 18));
        activeHeader.setForeground(Color.WHITE);
        activeHeader.setAlignmentX(Component.CENTER_ALIGNMENT);

        activeOrderIdLabel = createDetailLabel("Order ID", "None");
        activeRestaurantLabel = createDetailLabel("Restaurant", "None");
        activeCustomerLabel = createDetailLabel("Delivery To", "None");
        activeStatusLabel = createDetailLabel("Status", "Waiting for assignment");

        actionButton = createStyledButton("Accept & Drive to Restaurant", new Color(16, 185, 129));
        actionButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        actionButton.setEnabled(false);
        actionButton.addActionListener(e -> advanceDeliveryState());

        activeOrderPanel.add(activeHeader);
        activeOrderPanel.add(Box.createRigidArea(new Dimension(0, 20)));
        activeOrderPanel.add(activeOrderIdLabel);
        activeOrderPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        activeOrderPanel.add(activeRestaurantLabel);
        activeOrderPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        activeOrderPanel.add(activeCustomerLabel);
        activeOrderPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        activeOrderPanel.add(activeStatusLabel);
        activeOrderPanel.add(Box.createRigidArea(new Dimension(0, 30)));
        activeOrderPanel.add(actionButton);

        contentPanel.add(activeOrderPanel);
        mainPanel.add(contentPanel, BorderLayout.CENTER);
        add(mainPanel);
    }

    private JLabel createMetricLabel(String value, String name, Color valColor) {
        JLabel label = new JLabel("<html><body style='text-align: center;'><span style='font-size: 16px; font-weight: bold; color: " 
            + hexColor(valColor) + ";'>" + value + "</span><br/><span style='font-size: 11px; color: #aaaab0;'>" + name + "</span></body></html>");
        label.setHorizontalAlignment(SwingConstants.CENTER);
        return label;
    }

    private void updateMetricLabel(JLabel label, String value, String name, Color valColor) {
        label.setText("<html><body style='text-align: center;'><span style='font-size: 16px; font-weight: bold; color: " 
            + hexColor(valColor) + ";'>" + value + "</span><br/><span style='font-size: 11px; color: #aaaab0;'>" + name + "</span></body></html>");
    }

    private String hexColor(Color c) {
        return String.format("#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue());
    }

    private JLabel createDetailLabel(String title, String value) {
        JLabel label = new JLabel("<html><body style='width: 300px;'><b style='color: #aaaab0;'>" + title + ":</b> <span style='color: #ffffff;'>" + value + "</span></body></html>");
        label.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        label.setAlignmentX(Component.CENTER_ALIGNMENT);
        return label;
    }

    private void updateDetailLabel(JLabel label, String title, String value) {
        label.setText("<html><body style='width: 300px;'><b style='color: #aaaab0;'>" + title + ":</b> <span style='color: #ffffff;'>" + value + "</span></body></html>");
    }

    private JButton createStyledButton(String text, Color background) {
        JButton button = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2d.setColor(isEnabled() ? getBackground() : new Color(60, 60, 75));
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2d.setColor(isEnabled() ? getForeground() : new Color(120, 120, 130));
                FontMetrics fm = g2d.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(getText())) / 2;
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g2d.drawString(getText(), x, y);
                g2d.dispose();
            }
        };
        button.setFont(new Font("Segoe UI", Font.BOLD, 13));
        button.setBackground(background);
        button.setForeground(Color.WHITE);
        button.setBorder(BorderFactory.createEmptyBorder(8, 15, 8, 15));
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return button;
    }

    private void toggleConnection(boolean connect) {
        if (connect) {
            new Thread(() -> {
                try {
                    socket = new Socket(SERVER_HOST, SERVER_PORT);
                    outputStream = new ObjectOutputStream(socket.getOutputStream());
                    outputStream.flush();
                    inputStream = new ObjectInputStream(socket.getInputStream());

                    driverProfile.setStatus(DriverStatus.AVAILABLE);
                    driverProfile.setAvailable(true);

                    sendMessage(new Message(driverProfile.getId(), "SERVER", MessageType.LOGIN, driverProfile));
                    
                    startHeartbeatThread();
                    
                    SwingUtilities.invokeLater(() -> {
                        updateMetricLabel(statusLabel, "AVAILABLE", "Status", new Color(16, 185, 129));
                        onlineCheckBox.setSelected(true);
                        onlineCheckBox.setText("Go Offline");
                    });
                    
                    listenForBroadcasts();
                } catch (Exception ex) {
                    SwingUtilities.invokeLater(() -> {
                        JOptionPane.showMessageDialog(this, "Could not connect to server: " + ex.getMessage());
                        onlineCheckBox.setSelected(false);
                        updateMetricLabel(statusLabel, "OFFLINE", "Status", new Color(150, 150, 160));
                    });
                }
            }).start();
        } else {
            disconnect();
        }
    }

    private void startHeartbeatThread() {
        new Thread(() -> {
            try {
                while (socket != null && !socket.isClosed()) {
                    Thread.sleep(3000);
                    sendMessage(new Message(driverProfile.getId(), "SERVER", MessageType.HEARTBEAT, null));
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (Exception e) {
                // Ignore fails or socket closed
            }
        }, "Heartbeat-Thread").start();
    }

    private void disconnect() {
        try {
            if (socket != null && !socket.isClosed()) {
                sendMessage(new Message(driverProfile.getId(), "SERVER", MessageType.DISCONNECT, null));
                socket.close();
            }
        } catch (Exception ex) {
            // Ignored
        }
        driverProfile.setStatus(DriverStatus.OFFLINE);
        driverProfile.setAvailable(false);
        SwingUtilities.invokeLater(() -> {
            updateMetricLabel(statusLabel, "OFFLINE", "Status", new Color(150, 150, 160));
            onlineCheckBox.setSelected(false);
            onlineCheckBox.setText("Go Online");
            availableOrdersModel.setRowCount(0);
        });
    }

    private void listenForBroadcasts() {
        try {
            while (true) {
                Object obj = inputStream.readObject();
                if (obj instanceof Message) {
                    Message msg = (Message) obj;
                    if (msg.getType() == MessageType.DRIVER_BROADCAST) {
                        Order readyOrder = (Order) msg.getPayload();
                        SwingUtilities.invokeLater(() -> addAvailableOffer(readyOrder));
                    } else if (msg.getType() == MessageType.ORDER_ACCEPT) {
                        Order acceptedOrder = (Order) msg.getPayload();
                        SwingUtilities.invokeLater(() -> handleClaimSuccess(acceptedOrder));
                    } else if (msg.getType() == MessageType.DRIVER_ACCEPT_FAILED) {
                        String orderId = (String) msg.getPayload();
                        SwingUtilities.invokeLater(() -> handleClaimFailed(orderId));
                    } else if (msg.getType() == MessageType.ORDER_STATUS_UPDATE) {
                        Order order = (Order) msg.getPayload();
                        SwingUtilities.invokeLater(() -> handleOrderUpdate(order));
                    }
                }
            }
        } catch (Exception ex) {
            SwingUtilities.invokeLater(() -> {
                updateMetricLabel(statusLabel, "OFFLINE", "Status", new Color(150, 150, 160));
                onlineCheckBox.setSelected(false);
                availableOrdersModel.setRowCount(0);
            });
        }
    }

    private void addAvailableOffer(Order order) {
        if (currentOrder != null) {
            return;
        }
        for (Order o : availableOrders) {
            if (o.getOrderId().equals(order.getOrderId())) {
                return;
            }
        }
        availableOrders.add(order);
        
        StringBuilder itemsText = new StringBuilder();
        for (FoodItem item : order.getItems()) {
            itemsText.append(item.getName()).append(", ");
        }
        if (itemsText.length() > 0) {
            itemsText.setLength(itemsText.length() - 2);
        }

        double estEarnings = order.getTotalPrice() * 0.15 + 5.0;
        availableOrdersModel.addRow(new Object[]{
            order.getOrderId(),
            order.getRestaurant().getName(),
            itemsText.toString(),
            "$" + String.format("%.2f", estEarnings)
        });
    }

    private void attemptToClaimOrder(String orderId) {
        sendMessage(new Message(driverProfile.getId(), "SERVER", MessageType.DRIVER_ACCEPT, orderId));
    }

    private void handleClaimSuccess(Order order) {
        currentOrder = order;
        driverProfile.setStatus(DriverStatus.ASSIGNED);
        driverProfile.setAvailable(false);
        driverProfile.setCurrentOrderId(order.getOrderId());

        availableOrders.clear();
        availableOrdersModel.setRowCount(0);

        updateMetricLabel(statusLabel, "ASSIGNED", "Status", new Color(250, 180, 93));
        updateDetailLabel(activeOrderIdLabel, "Order ID", order.getOrderId());
        updateDetailLabel(activeRestaurantLabel, "Restaurant", order.getRestaurant().getName());
        updateDetailLabel(activeCustomerLabel, "Delivery To", order.getCustomer().getName() + " (" + order.getCustomer().getDeliveryAddress() + ")");
        updateDetailLabel(activeStatusLabel, "Status", "Claimed! Drive to Restaurant.");

        deliveryStep = 1;
        actionButton.setText("Start Driving to Restaurant");
        actionButton.setEnabled(true);
    }

    private void handleClaimFailed(String orderId) {
        availableOrders.removeIf(o -> o.getOrderId().equals(orderId));
        removeOfferFromTable(orderId);
        JOptionPane.showMessageDialog(this, "Offer " + orderId + " is no longer available (Claimed by another driver).");
    }

    private void removeOfferFromTable(String orderId) {
        for (int i = 0; i < availableOrdersModel.getRowCount(); i++) {
            if (availableOrdersModel.getValueAt(i, 0).equals(orderId)) {
                availableOrdersModel.removeRow(i);
                break;
            }
        }
    }

    private void handleOrderUpdate(Order order) {
        if (order.getStatus() == OrderStatus.DELIVERED) {
            if (currentOrder != null && currentOrder.getOrderId().equals(order.getOrderId())) {
                driverProfile.incrementCompletedDeliveries();
                driverProfile.addEarnings(order.getTotalPrice() * 0.15 + 5.0);
                driverProfile.setStatus(DriverStatus.AVAILABLE);
                driverProfile.setAvailable(true);
                driverProfile.setCurrentOrderId(null);
                
                updateMetricLabel(earningsLabel, "$" + String.format("%.2f", driverProfile.getTotalEarnings()), "Total Earnings", new Color(16, 185, 129));
                updateMetricLabel(deliveriesLabel, String.valueOf(driverProfile.getCompletedDeliveries()), "Deliveries", new Color(124, 93, 250));
                updateMetricLabel(statusLabel, "AVAILABLE", "Status", new Color(16, 185, 129));

                updateDetailLabel(activeOrderIdLabel, "Order ID", "None");
                updateDetailLabel(activeRestaurantLabel, "Restaurant", "None");
                updateDetailLabel(activeCustomerLabel, "Delivery To", "None");
                updateDetailLabel(activeStatusLabel, "Status", "Delivery successfully completed!");

                currentOrder = null;
                actionButton.setEnabled(false);
                actionButton.setText("No Active Order");
                deliveryStep = 0;
            }
        }
    }

    private void advanceDeliveryState() {
        if (currentOrder == null) {
            return;
        }

        if (deliveryStep == 1) {
            driverProfile.setStatus(DriverStatus.PICKING_UP);
            updateMetricLabel(statusLabel, "PICKING UP", "Status", new Color(250, 180, 93));
            updateDetailLabel(activeStatusLabel, "Status", "Driving to restaurant...");
            actionButton.setEnabled(false);

            new Thread(() -> {
                try {
                    Thread.sleep(4000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                SwingUtilities.invokeLater(() -> {
                    updateDetailLabel(activeStatusLabel, "Status", "Arrived at Restaurant. Pick up the food!");
                    actionButton.setText("Pick Up Food from Kitchen");
                    actionButton.setEnabled(true);
                    deliveryStep = 2;
                });
            }).start();

        } else if (deliveryStep == 2) {
            driverProfile.setStatus(DriverStatus.DELIVERING);
            currentOrder.setStatus(OrderStatus.PICKED_UP);
            updateMetricLabel(statusLabel, "DELIVERING", "Status", new Color(124, 93, 250));
            updateDetailLabel(activeStatusLabel, "Status", "Food picked up. Driving to Customer...");
            actionButton.setEnabled(false);

            sendMessage(new Message(driverProfile.getId(), "SERVER", MessageType.ORDER_STATUS_UPDATE, currentOrder));

            new Thread(() -> {
                try {
                    Thread.sleep(5000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                SwingUtilities.invokeLater(() -> {
                    updateDetailLabel(activeStatusLabel, "Status", "Arrived at customer's address.");
                    actionButton.setText("Confirm Delivery Complete");
                    actionButton.setEnabled(true);
                    deliveryStep = 3;
                });
            }).start();

        } else if (deliveryStep == 3) {
            currentOrder.setStatus(OrderStatus.DELIVERED);
            sendMessage(new Message(driverProfile.getId(), "SERVER", MessageType.ORDER_STATUS_UPDATE, currentOrder));
            actionButton.setEnabled(false);
        }
    }

    private void sendMessage(Message message) {
        try {
            synchronized (outputStream) {
                outputStream.writeObject(message);
                outputStream.flush();
                outputStream.reset(); // clear OOS object cache so mutated order objects are always re-serialized fully
            }
        } catch (Exception ex) {
            System.err.println("Failed to send message: " + ex.getMessage());
        }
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
        SwingUtilities.invokeLater(() -> new DriverNode().setVisible(true));
    }
}
