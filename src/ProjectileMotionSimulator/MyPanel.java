package ProjectileMotionSimulator;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import javax.swing.*;
import javax.swing.event.ChangeListener;

public class MyPanel extends JPanel implements ActionListener {
    // Fallback size used only before the window is realized/maximized
    private static final int DEFAULT_WIDTH = 1200;
    private static final int DEFAULT_HEIGHT = 800;

    // Size of the projectile marker
    private static final int DOT_DIAMETER = 8;
    private static final int DOT_RADIUS = DOT_DIAMETER / 2;

    // Worst case launch used to pick a default scale that fits the window at 100% zoom
    private static final double MAX_SPEED = 50;      // m/s
    private static final double MAX_ANGLE_DEG = 45;  // degrees
    private static final int TOP_MARGIN = 60;         // px of clearance above the peak

    private static final double METERS_TO_FEET = 3.28084;

    // Zoom bounds, as a percentage shown on the slider
    private static final int ZOOM_MIN_PERCENT = 20;
    private static final int ZOOM_MAX_PERCENT = 500;
    private static final int ZOOM_DEFAULT_PERCENT = 100;
    private static final double WHEEL_ZOOM_STEP = 1.1;

    // Animation timer
    Timer timer;

    // Physics position/velocity, in meters and m/s (y is positive = upward)
    double xMeters = 0;
    double yMeters = 0;
    double xVelocity = 0;  // m/s
    double yVelocity = 0;  // m/s

    // Physics constants
    double gravity = 9.8;     // m/s²
    double timeStep = 0.02;   // seconds per frame (~50 FPS)

    // Pixels-per-meter at 100% zoom, fitted to the window; combined with zoomFactor for rendering
    double baseScale = 100;
    double zoomFactor = 1.0;

    // Tracking variables
    ArrayList<Point2D.Double> path;   // path of the projectile, in meters
    double maxHeightMeters = 0;
    double peakXMeters = 0;
    boolean simulationRunning = false;
    boolean imperialUnits = false;

    // Notified when a run lands, so the GUI can re-enable the start button
    private Runnable onSimulationEnd;

    // UI components
    JButton infoButton;
    JLabel infoLabel;
    JSlider zoomSlider;
    JLabel zoomLabel;

    // Sky gradient colors
    private static final Color SKY_TOP = new Color(90, 170, 235);
    private static final Color SKY_HORIZON = new Color(200, 232, 250);
    private static final Color GROUND_COLOR = new Color(96, 173, 94);
    private static final int GROUND_HEIGHT = 24;

    // Trajectory line style
    private static final Color TRAIL_COLOR = Color.BLACK;
    private static final Stroke TRAIL_STROKE = new BasicStroke(3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);

    // Overlay (peak/range annotation) style
    private static final Color OVERLAY_COLOR = new Color(192, 57, 43);
    private static final Stroke GUIDE_STROKE = new BasicStroke(1.5f, BasicStroke.CAP_BUTT,
            BasicStroke.JOIN_MITER, 10, new float[]{6, 5}, 0);
    private static final Font OVERLAY_FONT = new Font("Segoe UI", Font.BOLD, 13);

    MyPanel() {
        this.setPreferredSize(new Dimension(DEFAULT_WIDTH, DEFAULT_HEIGHT));

        timer = new Timer((int)(timeStep * 1000), this);
        path = new ArrayList<>();

        // Info button + label
        infoButton = new RoundedButton("Show Results");
        infoButton.addActionListener(this);
        infoLabel = new JLabel();
        infoLabel.setFont(new Font("Segoe UI", Font.BOLD, 15));
        infoLabel.setForeground(new Color(30, 45, 60));
        infoLabel.setHorizontalAlignment(SwingConstants.CENTER);

        // Zoom controls
        zoomLabel = new JLabel("Zoom: 100%");
        zoomLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        zoomLabel.setForeground(new Color(30, 45, 60));

        zoomSlider = new JSlider(ZOOM_MIN_PERCENT, ZOOM_MAX_PERCENT, ZOOM_DEFAULT_PERCENT);
        zoomSlider.setPreferredSize(new Dimension(160, zoomSlider.getPreferredSize().height));
        zoomSlider.setOpaque(false);
        ChangeListener onZoomChange = e -> {
            zoomFactor = zoomSlider.getValue() / 100.0;
            zoomLabel.setText("Zoom: " + zoomSlider.getValue() + "%");
            repaint();
        };
        zoomSlider.addChangeListener(onZoomChange);

        // Mouse wheel over the panel adjusts the zoom slider (and stays in sync with it)
        addMouseWheelListener(e -> {
            double newPercent = zoomSlider.getValue() * Math.pow(WHEEL_ZOOM_STEP, -e.getWheelRotation());
            zoomSlider.setValue((int) Math.round(newPercent));
        });

        setLayout(new FlowLayout(FlowLayout.CENTER, 16, 14));
        add(infoButton);
        add(infoLabel);
        add(zoomLabel);
        add(zoomSlider);
    }

    private double effectiveScale() {
        return baseScale * zoomFactor;
    }

    private int toPixelX(double meters) {
        return (int) Math.round(meters * effectiveScale());
    }

    private int toPixelY(double meters) {
        int groundY = getHeight() - GROUND_HEIGHT;
        return (int) Math.round(groundY - DOT_RADIUS - meters * effectiveScale());
    }

    @Override
    public void paintComponent(Graphics g) {
        Graphics2D g2D = (Graphics2D) g;
        g2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Sky background
        g2D.setPaint(new GradientPaint(0, 0, SKY_TOP, 0, getHeight() - GROUND_HEIGHT, SKY_HORIZON));
        g2D.fillRect(0, 0, getWidth(), getHeight());

        // Ground strip
        g2D.setColor(GROUND_COLOR);
        g2D.fillRect(0, getHeight() - GROUND_HEIGHT, getWidth(), GROUND_HEIGHT);

        // Draw trajectory as a solid line
        if (path.size() > 1) {
            g2D.setStroke(TRAIL_STROKE);
            g2D.setColor(TRAIL_COLOR);
            for (int i = 1; i < path.size(); i++) {
                Point2D.Double p1 = path.get(i - 1);
                Point2D.Double p2 = path.get(i);
                g2D.drawLine(toPixelX(p1.x), toPixelY(p1.y), toPixelX(p2.x), toPixelY(p2.y));
            }
        }

        // Overlay: peak height and range annotations
        if (path.size() > 1) {
            drawResultsOverlay(g2D);
        }

        // Draw the projectile as a small black dot
        g2D.setColor(Color.BLACK);
        int px = toPixelX(xMeters);
        int py = toPixelY(yMeters);
        g2D.fillOval(px - DOT_RADIUS, py - DOT_RADIUS, DOT_DIAMETER, DOT_DIAMETER);
    }

    private void drawResultsOverlay(Graphics2D g2D) {
        Stroke originalStroke = g2D.getStroke();
        Font originalFont = g2D.getFont();
        g2D.setColor(OVERLAY_COLOR);
        g2D.setFont(OVERLAY_FONT);

        int peakPx = toPixelX(peakXMeters);
        int peakPy = toPixelY(maxHeightMeters);
        int groundPy = toPixelY(0);
        int currentPx = toPixelX(xMeters);

        // Vertical guide from the peak down to the ground, marking max height
        g2D.setStroke(GUIDE_STROKE);
        g2D.drawLine(peakPx, peakPy, peakPx, groundPy);
        g2D.fillOval(peakPx - 4, peakPy - 4, 8, 8);
        g2D.drawString(formatDistance(maxHeightMeters) + " high", peakPx + 8, peakPy + 4);

        // Horizontal guide along the ground, marking range
        g2D.drawLine(toPixelX(0), groundPy, currentPx, groundPy);
        g2D.fillOval(currentPx - 4, groundPy - 4, 8, 8);
        g2D.drawString(formatDistance(xMeters) + " range", currentPx - 60, groundPy - 10);

        g2D.setStroke(originalStroke);
        g2D.setFont(originalFont);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == infoButton) {
            updateResultsLabel();
        }
        else if (simulationRunning) {
            // Update velocity and position using physics (y positive = upward)
            yVelocity -= gravity * timeStep;
            xMeters += xVelocity * timeStep;
            yMeters += yVelocity * timeStep;

            // Track the max height reached
            if (yMeters > maxHeightMeters) {
                maxHeightMeters = yMeters;
                peakXMeters = xMeters;
            }

            // Stop when hitting the ground
            if (yMeters <= 0) {
                yMeters = 0;
                simulationRunning = false;
                timer.stop();
                updateResultsLabel();
                if (onSimulationEnd != null) {
                    onSimulationEnd.run();
                }
            }

            // Save path point
            path.add(new Point2D.Double(xMeters, yMeters));
            repaint();
        }
    }

    // Computes and displays the results for the current/most recent run, in the active unit system
    private void updateResultsLabel() {
        infoLabel.setText("Max Height: " + formatDistance(maxHeightMeters)
                + "   Distance: " + formatDistance(xMeters));
    }

    private String formatDistance(double meters) {
        return imperialUnits
                ? String.format("%.2f ft", meters * METERS_TO_FEET)
                : String.format("%.2f m", meters);
    }

    // Picks pixels-per-meter (at 100% zoom) so a MAX_SPEED launch at MAX_ANGLE_DEG fits the current window
    private double computeBaseScale() {
        double maxRangeMeters = MAX_SPEED * MAX_SPEED
                * Math.sin(Math.toRadians(2 * MAX_ANGLE_DEG)) / gravity;
        double maxHeightMeters = Math.pow(MAX_SPEED * Math.sin(Math.toRadians(MAX_ANGLE_DEG)), 2)
                / (2 * gravity);

        int usableWidth = Math.max(getWidth() - DOT_DIAMETER, 100);
        int usableHeight = Math.max(getHeight() - GROUND_HEIGHT - DOT_DIAMETER - TOP_MARGIN, 100);

        double scaleX = usableWidth / maxRangeMeters;
        double scaleY = usableHeight / maxHeightMeters;

        // 0.95 safety margin so the ball never touches the edges exactly
        return Math.min(scaleX, scaleY) * 0.95;
    }

    // Called by GUI when user starts a new simulation
    public void startSimulation(double initialVelocity, double launchAngle) {
        baseScale = computeBaseScale();

        // Reset position
        xMeters = 0;
        yMeters = 0;
        path.clear();
        maxHeightMeters = 0;
        peakXMeters = 0;
        simulationRunning = true;
        infoLabel.setText("");

        // Convert input velocity into components (m/s)
        xVelocity = initialVelocity * Math.cos(Math.toRadians(launchAngle));
        yVelocity = initialVelocity * Math.sin(Math.toRadians(launchAngle));

        timer.start();
    }

    public boolean isRunning() {
        return simulationRunning;
    }

    public double getMaxHeight() {
        return maxHeightMeters;
    }

    public double getRange() {
        return xMeters;
    }

    public void setImperialUnits(boolean imperial) {
        this.imperialUnits = imperial;
        // Refresh an already-displayed result in the newly selected units
        if (!path.isEmpty() && !simulationRunning) {
            updateResultsLabel();
        }
    }

    public void setOnSimulationEnd(Runnable callback) {
        this.onSimulationEnd = callback;
    }
}
