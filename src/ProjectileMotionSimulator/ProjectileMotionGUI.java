package ProjectileMotionSimulator;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;

public class ProjectileMotionGUI extends JFrame implements ActionListener {
    private static final Color HEADER_BG = new Color(30, 45, 60);
    private static final Color HEADER_TEXT = new Color(236, 240, 241);
    private static final Color ERROR_COLOR = new Color(231, 76, 60);

    private static final double MPH_TO_MS = 0.44704;

    private static final String METRIC_LABEL = "Metric (m/s, m)";
    private static final String IMPERIAL_LABEL = "Imperial (mph, ft)";

    private JLabel velocityLabel, angleLabel, errorLabel;
    private JTextField velocityField, angleField;
    private JComboBox<String> unitsBox;
    private JButton startButton;
    private MyPanel animationPanel;

    public ProjectileMotionGUI() {
        super("Projectile Motion Simulation");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        // Create input components
        JPanel inputPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 16));
        inputPanel.setBackground(HEADER_BG);
        inputPanel.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));

        velocityLabel = styledLabel("Initial Velocity (m/s):");
        velocityField = styledField();
        angleLabel = styledLabel("Launch Angle (degrees):");
        angleField = styledField();

        unitsBox = new JComboBox<>(new String[]{METRIC_LABEL, IMPERIAL_LABEL});
        unitsBox.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        unitsBox.addItemListener(e -> {
            if (e.getStateChange() == ItemEvent.SELECTED) {
                boolean imperial = isImperialSelected();
                velocityLabel.setText(imperial ? "Initial Velocity (mph):" : "Initial Velocity (m/s):");
                animationPanel.setImperialUnits(imperial);
            }
        });

        startButton = new RoundedButton("Start Simulation");
        errorLabel = new JLabel(" ");
        errorLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        errorLabel.setForeground(ERROR_COLOR);

        inputPanel.add(velocityLabel);
        inputPanel.add(velocityField);
        inputPanel.add(angleLabel);
        inputPanel.add(angleField);
        inputPanel.add(unitsBox);
        inputPanel.add(startButton);
        inputPanel.add(errorLabel);

        // Create animation panel
        animationPanel = new MyPanel();
        animationPanel.setOnSimulationEnd(() -> startButton.setEnabled(true));

        // Add components to the frame
        add(inputPanel, BorderLayout.NORTH);
        add(animationPanel, BorderLayout.CENTER);

        // Add action listener to the start button
        startButton.addActionListener(this);

        pack();
        setExtendedState(JFrame.MAXIMIZED_BOTH); // Open full-size
        setVisible(true);
    }

    private JLabel styledLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        label.setForeground(HEADER_TEXT);
        return label;
    }

    private JTextField styledField() {
        JTextField field = new JTextField(6);
        field.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(149, 165, 166)),
                BorderFactory.createEmptyBorder(4, 6, 4, 6)));
        return field;
    }

    private boolean isImperialSelected() {
        return IMPERIAL_LABEL.equals(unitsBox.getSelectedItem());
    }

    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == startButton) {
            double enteredVelocity, launchAngle;
            try {
                enteredVelocity = Double.parseDouble(velocityField.getText().trim());
                launchAngle = Double.parseDouble(angleField.getText().trim());
            } catch (NumberFormatException ex) {
                showError("Please enter valid numbers for velocity and angle.");
                return;
            }

            if (enteredVelocity <= 0) {
                showError("Velocity must be greater than 0.");
                return;
            }
            if (launchAngle <= 0 || launchAngle >= 90) {
                showError("Angle must be between 0 and 90 degrees.");
                return;
            }

            clearError();
            double velocityMs = isImperialSelected() ? enteredVelocity * MPH_TO_MS : enteredVelocity;

            // Start simulation
            startButton.setEnabled(false);
            animationPanel.startSimulation(velocityMs, launchAngle);
        }
    }

    private void showError(String message) {
        errorLabel.setText(message);
    }

    private void clearError() {
        errorLabel.setText(" ");
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ProjectileMotionGUI());
    }
}
