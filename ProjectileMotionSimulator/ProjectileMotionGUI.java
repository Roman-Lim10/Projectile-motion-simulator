package ProjectileMotionSimulator;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;

public class ProjectileMotionGUI extends JFrame implements ActionListener {
    private JLabel velocityLabel, angleLabel;
    private JTextField velocityField, angleField;
    private JButton startButton;
    private JLabel maxDisplacementLabel, distanceXLabel; // Added labels
    private MyPanel animationPanel;

    public ProjectileMotionGUI() {
        super("Projectile Motion Simulation");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        // Create input components
        JPanel inputPanel = new JPanel();
        velocityLabel = new JLabel("Initial Velocity (m/s):");
        velocityField = new JTextField(10);
        angleLabel = new JLabel("Launch Angle (degrees):");
        angleField = new JTextField(10);
        startButton = new JButton("Start Simulation");

        inputPanel.add(velocityLabel);
        inputPanel.add(velocityField);
        inputPanel.add(angleLabel);
        inputPanel.add(angleField);
        inputPanel.add(startButton);

        // Create labels to display max displacement and distance traveled in x-plane
        maxDisplacementLabel = new JLabel("Max Displacement: ");
        distanceXLabel = new JLabel("Distance in X: ");

        // Create animation panel
        animationPanel = new MyPanel();

        // Add components to the frame
        add(inputPanel, BorderLayout.NORTH);
        add(animationPanel, BorderLayout.CENTER);
        add(maxDisplacementLabel, BorderLayout.SOUTH);
        add(distanceXLabel, BorderLayout.SOUTH);

        // Add action listener to the start button
        startButton.addActionListener(this);

        pack();
        setLocationRelativeTo(null); // Center the frame on the screen
        setVisible(true);
    }

    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == startButton) {
            // Get user input
            double initialVelocity = Double.parseDouble(velocityField.getText());
            double launchAngle = Double.parseDouble(angleField.getText());

            // Start simulation
            animationPanel.startSimulation(initialVelocity, launchAngle);
        }
    }


    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ProjectileMotionGUI());
    }
}
