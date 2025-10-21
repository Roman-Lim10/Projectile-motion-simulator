package ProjectileMotionSimulator;

import java.awt.*;
import javax.swing.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.awt.image.BufferedImage;

public class MyPanel extends JPanel implements ActionListener {
    // Panel dimensions
    final int PANEL_WIDTH = 1200;
    final int PANEL_HEIGHT = 800;

    // Image of the projectile
    Image ball;

    // Animation timer
    Timer timer;

    // Physics variables
    double x = 0;
    double y = 0;
    double xVelocity = 0;  // m/s
    double yVelocity = 0;  // m/s

    // Physics constants
    double gravity = 9.8;     // m/s²
    double timeStep = 0.02;   // seconds per frame (~50 FPS)
    double scale = 100;       // 100 pixels = 1 meter

    // Tracking variables
    ArrayList<Point> path;    // path of the projectile (in pixels)
    double maxDisplacement = 0;  // y (in pixels)
    boolean simulationRunning = false;

    // UI components
    JButton infoButton;
    JLabel infoLabel;

    MyPanel() {
        this.setPreferredSize(new Dimension(PANEL_WIDTH, PANEL_HEIGHT));
        this.setBackground(Color.WHITE);

        // Try to load image safely
        try {
            java.net.URL imageURL = getClass().getResource("Ball.jpg");
            if (imageURL == null) {
                throw new IllegalArgumentException("Ball.jpg not found");
            }
            ball = new ImageIcon(imageURL).getImage();
        } catch (Exception e) {
            System.err.println("Could not load Ball.jpg, using fallback circle.");
            ball = new BufferedImage(20, 20, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = ((BufferedImage) ball).createGraphics();
            g2.setColor(Color.RED);
            g2.fillOval(0, 0, 20, 20);
            g2.dispose();
        }

        timer = new Timer((int)(timeStep * 1000), this);
        path = new ArrayList<>();

        // Info button + label
        infoButton = new JButton("Show Results");
        infoButton.addActionListener(this);
        infoLabel = new JLabel();
        infoLabel.setHorizontalAlignment(SwingConstants.CENTER);

        add(infoButton);
        add(infoLabel);
    }

    @Override
    public void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2D = (Graphics2D) g;

        int ballWidth = ball.getWidth(null) / 12;
        int ballHeight = ball.getHeight(null) / 12;

        g2D.drawImage(ball, (int) x, (int) y, ballWidth, ballHeight, null);

        // Draw path
        g2D.setColor(Color.BLACK);
        for (Point point : path) {
            g2D.fillOval((int) point.getX(), (int) point.getY(), 5, 5);
        }
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == infoButton) {
            // Display results when button pressed
            double maxHeight = (PANEL_HEIGHT - maxDisplacement) / scale;
            double distance = x / scale;
            infoLabel.setText(String.format("Max Height: %.2f m   Distance: %.2f m", maxHeight, distance));
        } 
        else if (simulationRunning) {
            // Update velocities and positions using physics
            yVelocity += gravity * timeStep;          // m/s² * s
            x += xVelocity * timeStep * scale;        // convert m → px
            y += yVelocity * timeStep * scale;

            // Track the max height (lowest pixel value)
            if (y < maxDisplacement) {
                maxDisplacement = y;
            }

            // Stop when hitting the ground
            if (y >= PANEL_HEIGHT - (ball.getHeight(null) / 12)) {
                y = PANEL_HEIGHT - (ball.getHeight(null) / 12);
                simulationRunning = false;
                timer.stop();
            }

            // Save path point
            path.add(new Point((int) x, (int) y));
            repaint();
        }
    }

    // Called by GUI when user starts a new simulation
    public void startSimulation(double initialVelocity, double launchAngle) {
        // Reset positions
        x = 0;
        y = PANEL_HEIGHT - (ball.getHeight(null) / 12);
        path.clear();
        maxDisplacement = PANEL_HEIGHT;
        simulationRunning = true;

        // Convert input velocity into components (m/s)
        xVelocity = initialVelocity * Math.cos(Math.toRadians(launchAngle));
        yVelocity = -initialVelocity * Math.sin(Math.toRadians(launchAngle)); // upward = negative

        timer.start();
    }

    public boolean isRunning() {
        return simulationRunning;
    }

    public double getMaxHeight() {
        return (PANEL_HEIGHT - maxDisplacement) / scale;
    }

    public double getRange() {
        return x / scale;
    }
}
