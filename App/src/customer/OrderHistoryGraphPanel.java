package customer;

import common.FoodItem;
import common.Order;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;

public class OrderHistoryGraphPanel extends JPanel {
    private List<Order> orders = new ArrayList<>();
    private final List<HoverArea> hoverAreas = new ArrayList<>();
    private String currentTooltip = null;
    private Point tooltipPoint = null;

    private static class HoverArea {
        Shape shape;
        String tooltipText;

        HoverArea(Shape shape, String tooltipText) {
            this.shape = shape;
            this.tooltipText = tooltipText;
        }
    }

    public OrderHistoryGraphPanel() {
        setBackground(new Color(42, 42, 53));
        setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(60, 60, 75), 1, true),
            BorderFactory.createEmptyBorder(15, 15, 15, 15)
        ));

        // Add mouse listeners for interactive tooltips
        MouseAdapter mouseHandler = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                Point p = e.getPoint();
                String newTooltip = null;
                synchronized (hoverAreas) {
                    for (HoverArea area : hoverAreas) {
                        if (area.shape.contains(p)) {
                            newTooltip = area.tooltipText;
                            break;
                        }
                    }
                }
                if ((newTooltip == null && currentTooltip != null) ||
                    (newTooltip != null && !newTooltip.equals(currentTooltip))) {
                    currentTooltip = newTooltip;
                    tooltipPoint = p;
                    repaint();
                } else if (currentTooltip != null) {
                    tooltipPoint = p;
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                currentTooltip = null;
                tooltipPoint = null;
                repaint();
            }
        };

        addMouseListener(mouseHandler);
        addMouseMotionListener(mouseHandler);
    }

    public void setOrders(List<Order> orders) {
        this.orders = orders != null ? orders : new ArrayList<>();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g.create();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        Insets insets = getInsets();
        int width = getWidth() - insets.left - insets.right;
        int height = getHeight() - insets.top - insets.bottom;

        // Draw Title
        g2d.setFont(new Font("Segoe UI", Font.BOLD, 16));
        g2d.setColor(Color.WHITE);
        g2d.drawString("Order Analytics", insets.left, insets.top + 20);

        // Filter and display up to the last 10 orders chronologically
        List<Order> displayOrders = new ArrayList<>();
        int limit = 10;
        int start = Math.max(0, orders.size() - limit);
        for (int i = start; i < orders.size(); i++) {
            displayOrders.add(orders.get(i));
        }

        // Draw legend at top-right
        drawLegend(g2d, insets.left + width, insets.top + 10);

        if (displayOrders.isEmpty()) {
            drawEmptyState(g2d, insets.left + width / 2, insets.top + height / 2);
            g2d.dispose();
            return;
        }

        // Calculate plot bounds
        int titleHeight = 35;
        int topY = insets.top + titleHeight + 15;
        int bottomY = insets.top + height - 35;
        int leftX = insets.left + 50;
        int rightX = insets.left + width - 50;
        int plotHeight = bottomY - topY;
        int plotWidth = rightX - leftX;

        // Find max cost and max items
        double maxCost = 10.0;
        int maxItems = 5;
        for (Order o : displayOrders) {
            if (o.getTotalPrice() > maxCost) {
                maxCost = o.getTotalPrice();
            }
            if (o.getItems().size() > maxItems) {
                maxItems = o.getItems().size();
            }
        }

        // Round bounds to nice numbers for ticks
        maxCost = Math.ceil(maxCost / 10.0) * 10.0;
        maxItems = (int) (Math.ceil(maxItems / 5.0) * 5);

        // Draw grid lines and Y-axis tick labels
        g2d.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        FontMetrics fm = g2d.getFontMetrics();
        for (int i = 0; i <= 4; i++) {
            double ratio = i / 4.0;
            int y = (int) (bottomY - ratio * plotHeight);

            // Draw horizontal gridline (semi-transparent)
            g2d.setColor(new Color(60, 60, 75, 100));
            g2d.drawLine(leftX, y, rightX, y);

            // Left tick label (Cost $)
            g2d.setColor(new Color(16, 185, 129));
            String leftLabel = String.format("$%.0f", ratio * maxCost);
            int lw = fm.stringWidth(leftLabel);
            g2d.drawString(leftLabel, leftX - lw - 8, y + fm.getAscent() / 2 - 2);

            // Right tick label (Items Count)
            g2d.setColor(new Color(124, 93, 250));
            String rightLabel = String.valueOf((int) (ratio * maxItems));
            g2d.drawString(rightLabel, rightX + 8, y + fm.getAscent() / 2 - 2);
        }

        // Y-Axes vertical lines
        g2d.setColor(new Color(60, 60, 75));
        g2d.drawLine(leftX, topY, leftX, bottomY);
        g2d.drawLine(rightX, topY, rightX, bottomY);

        // Draw bars and X-axis labels
        int n = displayOrders.size();
        int groupWidth = plotWidth / n;
        int groupGap = (int) (groupWidth * 0.25);
        int innerGroupWidth = groupWidth - groupGap;
        int barWidth = (int) (innerGroupWidth * 0.45);
        int barGap = (int) (innerGroupWidth * 0.1);

        synchronized (hoverAreas) {
            hoverAreas.clear();

            for (int i = 0; i < n; i++) {
                Order order = displayOrders.get(i);
                int groupLeft = leftX + (i * groupWidth) + (groupGap / 2);
                int xCost = groupLeft;
                int xItems = groupLeft + barWidth + barGap;

                // Heights based on proportions
                double costRatio = order.getTotalPrice() / maxCost;
                int hCost = (int) (costRatio * plotHeight);
                int yCost = bottomY - hCost;

                double itemsRatio = (double) order.getItems().size() / maxItems;
                int hItems = (int) (itemsRatio * plotHeight);
                int yItems = bottomY - hItems;

                // Draw Cost Bar
                if (hCost > 0) {
                    GradientPaint costGradient = new GradientPaint(
                        xCost, yCost, new Color(16, 185, 129),
                        xCost, bottomY, new Color(6, 95, 70)
                    );
                    g2d.setPaint(costGradient);
                    RoundRectangle2D.Double roundBar = new RoundRectangle2D.Double(xCost, yCost, barWidth, hCost, 6, 6);
                    g2d.fill(roundBar);
                    // Flatten bottom
                    if (hCost > 3) {
                        g2d.fill(new Rectangle2D.Double(xCost, bottomY - 3, barWidth, 3));
                    }
                    hoverAreas.add(new HoverArea(new Rectangle2D.Double(xCost, yCost, barWidth, hCost),
                        "Order " + order.getOrderId() + "\nRestaurant: " + (order.getRestaurant() != null ? order.getRestaurant().getName() : "Unknown") + "\nCost: $" + String.format("%.2f", order.getTotalPrice())));
                }

                // Draw Items Bar
                if (hItems > 0) {
                    GradientPaint itemsGradient = new GradientPaint(
                        xItems, yItems, new Color(124, 93, 250),
                        xItems, bottomY, new Color(76, 29, 149)
                    );
                    g2d.setPaint(itemsGradient);
                    RoundRectangle2D.Double roundBar = new RoundRectangle2D.Double(xItems, yItems, barWidth, hItems, 6, 6);
                    g2d.fill(roundBar);
                    // Flatten bottom
                    if (hItems > 3) {
                        g2d.fill(new Rectangle2D.Double(xItems, bottomY - 3, barWidth, 3));
                    }
                    hoverAreas.add(new HoverArea(new Rectangle2D.Double(xItems, yItems, barWidth, hItems),
                        "Order " + order.getOrderId() + "\nRestaurant: " + (order.getRestaurant() != null ? order.getRestaurant().getName() : "Unknown") + "\nItems: " + order.getItems().size()));
                }

                // Draw values on top of bars if there is space
                g2d.setFont(new Font("Segoe UI", Font.BOLD, 9));
                if (hCost > 15) {
                    g2d.setColor(new Color(200, 255, 220));
                    String valStr = String.format("$%.0f", order.getTotalPrice());
                    int valW = g2d.getFontMetrics().stringWidth(valStr);
                    g2d.drawString(valStr, xCost + barWidth / 2 - valW / 2, yCost - 3);
                }
                if (hItems > 15) {
                    g2d.setColor(new Color(220, 210, 255));
                    String valStr = String.valueOf(order.getItems().size());
                    int valW = g2d.getFontMetrics().stringWidth(valStr);
                    g2d.drawString(valStr, xItems + barWidth / 2 - valW / 2, yItems - 3);
                }

                // X-Axis labels (Order IDs shortened)
                g2d.setFont(new Font("Segoe UI", Font.PLAIN, 10));
                g2d.setColor(new Color(150, 150, 160));
                String labelStr = order.getOrderId();
                if (labelStr.length() > 6) {
                    labelStr = labelStr.substring(labelStr.length() - 5);
                }
                int lw = g2d.getFontMetrics().stringWidth(labelStr);
                int labelX = groupLeft + innerGroupWidth / 2 - lw / 2;
                g2d.drawString(labelStr, labelX, bottomY + 18);
            }
        }

        // Draw bottom horizontal axis line
        g2d.setColor(new Color(60, 60, 75));
        g2d.drawLine(leftX, bottomY, rightX, bottomY);

        // Draw Interactive Tooltip if active
        if (currentTooltip != null && tooltipPoint != null) {
            drawTooltip(g2d);
        }

        g2d.dispose();
    }

    private void drawLegend(Graphics2D g2d, int rightX, int topY) {
        g2d.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        FontMetrics fm = g2d.getFontMetrics();

        String label1 = "Cost ($)";
        String label2 = "Items Count";

        int w2 = fm.stringWidth(label2);
        int w1 = fm.stringWidth(label1);

        int gap = 20;
        int rectSize = 10;

        // Position 2: Items Count
        int x2 = rightX - w2;
        int rectX2 = x2 - rectSize - 6;

        // Position 1: Cost ($)
        int x1 = rectX2 - gap - w1;
        int rectX1 = x1 - rectSize - 6;

        // Draw Cost Legend
        g2d.setPaint(new Color(16, 185, 129));
        g2d.fillRoundRect(rectX1, topY + 4, rectSize, rectSize, 3, 3);
        g2d.setColor(new Color(200, 200, 210));
        g2d.drawString(label1, x1, topY + 14);

        // Draw Items Legend
        g2d.setPaint(new Color(124, 93, 250));
        g2d.fillRoundRect(rectX2, topY + 4, rectSize, rectSize, 3, 3);
        g2d.setColor(new Color(200, 200, 210));
        g2d.drawString(label2, x2, topY + 14);
    }

    private void drawEmptyState(Graphics2D g2d, int cx, int cy) {
        g2d.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        g2d.setColor(new Color(150, 150, 160));
        String msg = "No order history available to display analytics.";
        int w = g2d.getFontMetrics().stringWidth(msg);
        g2d.drawString(msg, cx - w / 2, cy);
    }

    private void drawTooltip(Graphics2D g2d) {
        String[] lines = currentTooltip.split("\n");
        Font tooltipFont = new Font("Segoe UI", Font.PLAIN, 11);
        g2d.setFont(tooltipFont);
        FontMetrics tfm = g2d.getFontMetrics(tooltipFont);

        int tooltipWidth = 0;
        for (String line : lines) {
            int wLine = tfm.stringWidth(line);
            if (wLine > tooltipWidth) {
                tooltipWidth = wLine;
            }
        }
        tooltipWidth += 20; // padding
        int lineHeight = tfm.getHeight();
        int tooltipHeight = lines.length * lineHeight + 14;

        int tx = tooltipPoint.x + 12;
        int ty = tooltipPoint.y - 12 - tooltipHeight;
        if (tx + tooltipWidth > getWidth()) {
            tx = tooltipPoint.x - tooltipWidth - 12;
        }
        if (ty < 0) {
            ty = tooltipPoint.y + 12;
        }

        // Draw shadow
        g2d.setColor(new Color(0, 0, 0, 80));
        g2d.fillRoundRect(tx + 3, ty + 3, tooltipWidth, tooltipHeight, 8, 8);

        // Draw tooltip background
        g2d.setColor(new Color(25, 25, 35, 240));
        g2d.fillRoundRect(tx, ty, tooltipWidth, tooltipHeight, 8, 8);

        // Draw tooltip border
        g2d.setColor(new Color(124, 93, 250));
        g2d.setStroke(new BasicStroke(1.2f));
        g2d.drawRoundRect(tx, ty, tooltipWidth, tooltipHeight, 8, 8);

        // Draw tooltip text
        g2d.setColor(Color.WHITE);
        int textY = ty + tfm.getAscent() + 7;
        for (String line : lines) {
            g2d.drawString(line, tx + 10, textY);
            textY += lineHeight;
        }
    }
}
