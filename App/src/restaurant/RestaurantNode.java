package restaurant;

import common.*;
import java.awt.*;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

public class RestaurantNode extends JFrame {
    private static String SERVER_HOST = "localhost";
    private static final int SERVER_PORT = 12345;

    private Socket socket;
    private ObjectOutputStream outputStream;
    private ObjectInputStream inputStream;
    
    private Restaurant restaurantProfile;
    private final List<Order> activeOrders = new ArrayList<>();
    private final List<Order> completedOrders = new ArrayList<>();
    private final ExecutorService kitchenExecutor = Executors.newFixedThreadPool(3);

    private JLabel nameLabel;
    private JLabel activeOrdersCountLabel;
    private JLabel completedOrdersCountLabel;
    private JLabel averagePrepTimeLabel;

    private DefaultTableModel incomingTableModel;
    private DefaultTableModel preparingTableModel;
    private DefaultTableModel readyTableModel;
    private DefaultTableModel completedTableModel;

    private int totalPrepTimeSeconds = 0;
    private int prepCount = 0;

    public RestaurantNode() {
        if (!setupProfile()) {
            System.exit(0);
        }
        initializeWindow();
        initializeUI();
        connectToServer();
    }

    private boolean setupProfile() {
        String[] options = {"Pizza Hut", "KFC", "Savour Foods", "Burger King"};
        String selected = (String) JOptionPane.showInputDialog(
            null,
            "Choose Restaurant Profile to launch:",
            "MealSync Restaurant Node Setup",
            JOptionPane.QUESTION_MESSAGE,
            null,
            options,
            options[0]
        );

        if (selected == null) {
            return false;
        }

        String id = "REST_" + selected.toUpperCase().replace(" ", "_");
        double x = 0;
        double y = 0;
        String cuisine = "Fast Food";

        List<FoodItem> menu = new ArrayList<>();
        menu.add(new FoodItem("Fries", 2.49, "Appetizer", 3));

        if (selected.equals("Pizza Hut")) {
            cuisine = "Italian";
            x = 20.0;
            y = 35.0;
            menu.add(new FoodItem("Pizza", 8.99, "Main Course", 10));
            menu.add(new FoodItem("Garlic Bread", 3.49, "Appetizer", 4));
        } else if (selected.equals("KFC")) {
            cuisine = "Fast Food";
            x = -15.0;
            y = 10.0;
            menu.add(new FoodItem("Burger", 5.99, "Main Course", 5));
            menu.add(new FoodItem("Fried Chicken", 6.99, "Main Course", 7));
        } else if (selected.equals("Savour Foods")) {
            cuisine = "Pakistani";
            x = 40.0;
            y = -20.0;
            menu.add(new FoodItem("Biryani", 7.49, "Main Course", 12));
            menu.add(new FoodItem("Pulao Kabab", 6.99, "Main Course", 11));
        } else if (selected.equals("Burger King")) {
            cuisine = "Fast Food";
            x = -5.0;
            y = -40.0;
            menu.add(new FoodItem("Burger", 5.49, "Main Course", 5));
            menu.add(new FoodItem("Onion Rings", 2.99, "Appetizer", 4));
        }

        restaurantProfile = new Restaurant(id, selected, selected.toLowerCase() + "@mealsync.com", cuisine, x, y);
        for (FoodItem item : menu) {
            restaurantProfile.addMenuItem(item);
        }

        return true;
    }

    private void initializeWindow() {
        setTitle("MealSync Restaurant Dashboard - " + restaurantProfile.getName());
        setSize(950, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        getContentPane().setBackground(new Color(30, 30, 36));
    }

    private void initializeUI() {
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(new Color(30, 30, 36));

        JPanel statsPanel = new JPanel(new GridLayout(1, 4, 15, 0));
        statsPanel.setBackground(new Color(42, 42, 53));
        statsPanel.setBorder(new EmptyBorder(15, 20, 15, 20));

        nameLabel = createStatLabel(restaurantProfile.getName(), "Cuisine: " + restaurantProfile.getCuisineType());
        activeOrdersCountLabel = createStatLabel("0", "Active Orders");
        completedOrdersCountLabel = createStatLabel("0", "Orders Prepared Today");
        averagePrepTimeLabel = createStatLabel("0s", "Avg. Preparation Time");

        statsPanel.add(nameLabel);
        statsPanel.add(activeOrdersCountLabel);
        statsPanel.add(completedOrdersCountLabel);
        statsPanel.add(averagePrepTimeLabel);

        mainPanel.add(statsPanel, BorderLayout.NORTH);

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setBackground(new Color(42, 42, 53));
        tabbedPane.setForeground(Color.WHITE);
        tabbedPane.setFont(new Font("Segoe UI", Font.BOLD, 13));

        incomingTableModel = createTableModel();
        preparingTableModel = createTableModel();
        readyTableModel = createTableModel();
        completedTableModel = createTableModel();

        tabbedPane.addTab("Incoming Orders", createTablePanel(incomingTableModel, createPrepareButton()));
        tabbedPane.addTab("Preparing Kitchen", createTablePanel(preparingTableModel, null));
        tabbedPane.addTab("Ready for Pickup", createTablePanel(readyTableModel, null));
        tabbedPane.addTab("Completed", createTablePanel(completedTableModel, null));

        mainPanel.add(tabbedPane, BorderLayout.CENTER);
        add(mainPanel);
    }

    private JLabel createStatLabel(String title, String subtitle) {
        JLabel label = new JLabel("<html><body style='text-align: center;'><span style='font-size: 18px; font-weight: bold; color: #ffffff;'>" 
            + title + "</span><br/><span style='font-size: 12px; color: #aaaab0;'>" + subtitle + "</span></body></html>");
        label.setHorizontalAlignment(SwingConstants.CENTER);
        return label;
    }

    private void updateStatLabel(JLabel label, String title, String subtitle) {
        label.setText("<html><body style='text-align: center;'><span style='font-size: 18px; font-weight: bold; color: #ffffff;'>" 
            + title + "</span><br/><span style='font-size: 12px; color: #aaaab0;'>" + subtitle + "</span></body></html>");
    }

    private DefaultTableModel createTableModel() {
        return new DefaultTableModel(new String[]{"Order ID", "Customer", "Items", "Price", "Prep Time", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
    }

    private JPanel createTablePanel(DefaultTableModel model, JButton actionButton) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(new Color(30, 30, 36));
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));

        JTable table = new JTable(model);
        table.setBackground(new Color(42, 42, 53));
        table.setForeground(Color.WHITE);
        table.setGridColor(new Color(60, 60, 75));
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setRowHeight(25);
        table.getTableHeader().setBackground(new Color(60, 60, 75));
        table.getTableHeader().setForeground(Color.WHITE);
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 13));

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(60, 60, 75)));
        panel.add(scroll, BorderLayout.CENTER);

        if (actionButton != null) {
            JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            actionPanel.setBackground(new Color(30, 30, 36));
            actionPanel.add(actionButton);
            panel.add(actionPanel, BorderLayout.SOUTH);
        }

        return panel;
    }

    private JButton createPrepareButton() {
        JButton button = new JButton("Start Preparation") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2d.setColor(getBackground());
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2d.setColor(getForeground());
                FontMetrics fm = g2d.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(getText())) / 2;
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g2d.drawString(getText(), x, y);
                g2d.dispose();
            }
        };
        button.setFont(new Font("Segoe UI", Font.BOLD, 13));
        button.setBackground(new Color(124, 93, 250));
        button.setForeground(Color.WHITE);
        button.setBorder(BorderFactory.createEmptyBorder(8, 15, 8, 15));
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));

        button.addActionListener(e -> {
            JTabbedPane tabbed = (JTabbedPane) SwingUtilities.getAncestorOfClass(JTabbedPane.class, button);
            if (tabbed != null) {
                JPanel activePanel = (JPanel) tabbed.getComponentAt(0);
                JScrollPane scroll = (JScrollPane) activePanel.getComponent(0);
                JTable table = (JTable) scroll.getViewport().getView();
                int selectedRow = table.getSelectedRow();
                if (selectedRow != -1) {
                    String orderId = (String) incomingTableModel.getValueAt(selectedRow, 0);
                    startOrderPreparation(orderId);
                } else {
                    JOptionPane.showMessageDialog(this, "Please select an incoming order first.");
                }
            }
        });
        return button;
    }

    private void connectToServer() {
        new Thread(() -> {
            try {
                socket = new Socket(SERVER_HOST, SERVER_PORT);
                outputStream = new ObjectOutputStream(socket.getOutputStream());
                outputStream.flush();
                inputStream = new ObjectInputStream(socket.getInputStream());

                sendMessage(new Message(restaurantProfile.getId(), "SERVER", MessageType.LOGIN, restaurantProfile));
                
                startHeartbeatThread();
                
                listenForOrders();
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
                    sendMessage(new Message(restaurantProfile.getId(), "SERVER", MessageType.HEARTBEAT, null));
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (Exception e) {
                // Ignore socket closures or fails
            }
        }, "Heartbeat-Thread").start();
    }

    private void listenForOrders() {
        try {
            while (true) {
                Object obj = inputStream.readObject();
                if (obj instanceof Message) {
                    Message msg = (Message) obj;
                    if (msg.getType() == MessageType.ORDER_ASSIGNED_RESTAURANT) {
                        Order newOrder = (Order) msg.getPayload();
                        SwingUtilities.invokeLater(() -> receiveOrder(newOrder));
                    } else if (msg.getType() == MessageType.ORDER_STATUS_UPDATE) {
                        Order order = (Order) msg.getPayload();
                        SwingUtilities.invokeLater(() -> handleOrderUpdate(order));
                    }
                }
            }
        } catch (Exception ex) {
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Disconnected from server."));
        }
    }

    private void receiveOrder(Order order) {
        activeOrders.add(order);
        addOrderToTable(incomingTableModel, order);
        updateStatistics();
    }

    private void handleOrderUpdate(Order order) {
        if (order.getStatus() == OrderStatus.DELIVERED) {
            activeOrders.removeIf(o -> o.getOrderId().equals(order.getOrderId()));
            completedOrders.add(order);
            
            removeOrderFromTable(incomingTableModel, order.getOrderId());
            removeOrderFromTable(preparingTableModel, order.getOrderId());
            removeOrderFromTable(readyTableModel, order.getOrderId());
            
            addOrderToTable(completedTableModel, order);
            updateStatistics();
        } else {
            for (int i = 0; i < activeOrders.size(); i++) {
                if (activeOrders.get(i).getOrderId().equals(order.getOrderId())) {
                    activeOrders.set(i, order);
                    break;
                }
            }
            updateTableStatuses(order);
        }
    }

    private void updateTableStatuses(Order order) {
        updateTableRowStatus(incomingTableModel, order);
        updateTableRowStatus(preparingTableModel, order);
        updateTableRowStatus(readyTableModel, order);
    }

    private void updateTableRowStatus(DefaultTableModel model, Order order) {
        for (int i = 0; i < model.getRowCount(); i++) {
            if (model.getValueAt(i, 0).equals(order.getOrderId())) {
                model.setValueAt(order.getStatus().toString(), i, 5);
                break;
            }
        }
    }

    private void addOrderToTable(DefaultTableModel model, Order order) {
        StringBuilder itemsText = new StringBuilder();
        int totalPrep = 0;
        for (FoodItem item : order.getItems()) {
            itemsText.append(item.getName()).append(", ");
            totalPrep += item.getPreparationTimeSeconds();
        }
        if (itemsText.length() > 0) {
            itemsText.setLength(itemsText.length() - 2);
        }

        model.addRow(new Object[]{
            order.getOrderId(),
            order.getCustomer().getName(),
            itemsText.toString(),
            "$" + String.format("%.2f", order.getTotalPrice()),
            totalPrep + "s",
            order.getStatus().toString()
        });
    }

    private void removeOrderFromTable(DefaultTableModel model, String orderId) {
        for (int i = 0; i < model.getRowCount(); i++) {
            if (model.getValueAt(i, 0).equals(orderId)) {
                model.removeRow(i);
                break;
            }
        }
    }

    private void startOrderPreparation(String orderId) {
        Order orderToPrep = null;
        for (Order order : activeOrders) {
            if (order.getOrderId().equals(orderId)) {
                orderToPrep = order;
                break;
            }
        }

        if (orderToPrep != null) {
            orderToPrep.setStatus(OrderStatus.PREPARING);
            removeOrderFromTable(incomingTableModel, orderId);
            addOrderToTable(preparingTableModel, orderToPrep);

            sendMessage(new Message(restaurantProfile.getId(), "SERVER", MessageType.ORDER_STATUS_UPDATE, orderToPrep));

            final Order currentOrder = orderToPrep;
            kitchenExecutor.execute(() -> {
                int prepTime = 0;
                for (FoodItem item : currentOrder.getItems()) {
                    prepTime += item.getPreparationTimeSeconds();
                }
                final int finalPrepTime = prepTime;

                try {
                    Thread.sleep(finalPrepTime * 1000L);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }

                SwingUtilities.invokeLater(() -> {
                    currentOrder.setStatus(OrderStatus.READY);
                    removeOrderFromTable(preparingTableModel, currentOrder.getOrderId());
                    addOrderToTable(readyTableModel, currentOrder);
                    
                    totalPrepTimeSeconds += finalPrepTime;
                    prepCount++;
                    
                    sendMessage(new Message(restaurantProfile.getId(), "SERVER", MessageType.ORDER_STATUS_UPDATE, currentOrder));
                    updateStatistics();
                });
            });
        }
    }

    private void updateStatistics() {
        int active = 0;
        for (Order o : activeOrders) {
            if (o.getStatus() != OrderStatus.DELIVERED && o.getStatus() != OrderStatus.CANCELLED) {
                active++;
            }
        }
        updateStatLabel(activeOrdersCountLabel, String.valueOf(active), "Active Orders");
        updateStatLabel(completedOrdersCountLabel, String.valueOf(completedOrders.size()), "Orders Prepared Today");

        String avgPrepText = "0s";
        if (prepCount > 0) {
            avgPrepText = (totalPrepTimeSeconds / prepCount) + "s";
        }
        updateStatLabel(averagePrepTimeLabel, avgPrepText, "Avg. Preparation Time");
    }

    private void sendMessage(Message message) {
        try {
            synchronized (outputStream) {
                outputStream.writeObject(message);
                outputStream.flush();
                outputStream.reset(); // clear OOS object cache so mutated objects (e.g. Order status) are re-serialized fully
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
        SwingUtilities.invokeLater(() -> new RestaurantNode().setVisible(true));
    }
}
