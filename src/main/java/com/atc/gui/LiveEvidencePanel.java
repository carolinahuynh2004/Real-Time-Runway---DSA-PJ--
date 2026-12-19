package com.atc.gui;

import com.atc.model.FlightRequest;
import com.atc.verify.ScheduleValidator.ValidationResult;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.util.List;

public class LiveEvidencePanel extends JPanel {
    private final JLabel statusLabel = new JLabel("READY", SwingConstants.CENTER);
    private final JLabel totalDelayLabel = new JLabel("0 s");
    private final JLabel maxDelayLabel = new JLabel("0 s");
    private final JLabel executionTimeLabel = new JLabel("0.000 ms");
    private final JLabel memoryLabel = new JLabel("0.00 MB");
    private final JTextArea logArea = new JTextArea(10, 25);
    private static final String NL = "\n";

    // High-contrast colors
    private static final Color BG_READY   = new Color(34, 197, 94);   // green-500
    private static final Color BG_CONFLICT = new Color(239, 68, 68);  // red-500
    private static final Color FG_TEXT    = Color.WHITE;

    public LiveEvidencePanel() {
        setLayout(new BorderLayout(10, 10));
        setPreferredSize(new Dimension(360, 520));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(148, 163, 184)), "LIVE EVIDENCE",
                TitledBorder.CENTER, TitledBorder.TOP, new Font("SansSerif", Font.BOLD, 14)));

        // ---- Metrics panel: label - value pairs in aligned rows ----
        JPanel metricsPanel = new JPanel();
        metricsPanel.setLayout(new BoxLayout(metricsPanel, BoxLayout.Y_AXIS));
        metricsPanel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        metricsPanel.setBackground(Color.WHITE);

        // Status row: full-width label + value badge
        JPanel statusRow = new JPanel(new BorderLayout(8, 0));
        statusRow.setBackground(Color.WHITE);
        statusRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        JLabel statusCaption = new JLabel("Schedule Status:");
        statusCaption.setFont(new Font("SansSerif", Font.BOLD, 13));
        statusCaption.setForeground(new Color(15, 23, 42));
        statusLabel.setOpaque(true);
        statusLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        statusLabel.setForeground(FG_TEXT);
        statusLabel.setBackground(BG_READY);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        statusLabel.setPreferredSize(new Dimension(120, 24));
        statusRow.add(statusCaption, BorderLayout.WEST);
        statusRow.add(statusLabel, BorderLayout.EAST);
        metricsPanel.add(statusRow);
        metricsPanel.add(Box.createVerticalStrut(8));

        addMetricRow(metricsPanel, "Delay Total:", totalDelayLabel);
        addMetricRow(metricsPanel, "Maximum Delay:", maxDelayLabel);
        addMetricRow(metricsPanel, "Running Time:", executionTimeLabel);
        addMetricRow(metricsPanel, "RAM:", memoryLabel);

        add(metricsPanel, BorderLayout.NORTH);

        // ---- Incidents log with wrap text and real newlines ----
        logArea.setEditable(false);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        logArea.setLineWrap(true);
        logArea.setWrapStyleWord(true);
        logArea.setBackground(Color.WHITE);
        logArea.setForeground(new Color(15, 23, 42));
        JScrollPane scrollPane = new JScrollPane(logArea);
        scrollPane.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(148, 163, 184)), "Incidents",
                TitledBorder.LEFT, TitledBorder.TOP, new Font("SansSerif", Font.BOLD, 13)));
        add(scrollPane, BorderLayout.CENTER);
    }

    private void addMetricRow(JPanel panel, String labelText, JLabel valueLabel) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setBackground(Color.WHITE);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));

        JLabel label = new JLabel(labelText);
        label.setFont(new Font("SansSerif", Font.BOLD, 12));
        label.setForeground(new Color(15, 23, 42));
        label.setPreferredSize(new Dimension(110, 20)); // fixed width so labels align

        valueLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        valueLabel.setForeground(new Color(15, 23, 42));
        valueLabel.setHorizontalAlignment(SwingConstants.LEFT);

        row.add(label, BorderLayout.WEST);
        row.add(valueLabel, BorderLayout.CENTER);
        panel.add(row);
        panel.add(Box.createVerticalStrut(6));
    }

    public void updateMetrics(String algoName, List<FlightRequest> results, ValidationResult validation, double timeMs, double memoryMb) {
        // Status
        if (validation.isValid()) {
            long scheduledCount = results.stream().filter(f -> f.getStatus() == FlightRequest.FlightStatus.SCHEDULED).count();
            statusLabel.setText("SCHEDULED " + scheduledCount);
            statusLabel.setBackground(BG_READY);
            statusLabel.setForeground(FG_TEXT);
        } else {
            statusLabel.setText("CONFLICT");
            statusLabel.setBackground(BG_CONFLICT);
            statusLabel.setForeground(FG_TEXT);
        }

        int totalDelay = results.stream().mapToInt(FlightRequest::getDelay).sum();
        int maxDelay = results.stream().mapToInt(FlightRequest::getDelay).max().orElse(0);

        totalDelayLabel.setText(totalDelay + " s");
        maxDelayLabel.setText(maxDelay + " s");
        executionTimeLabel.setText(String.format("%.3f ms", timeMs));
        memoryLabel.setText(String.format("%.2f MB", memoryMb));

        // Build log with real newlines (System.lineSeparator())
        StringBuilder sb = new StringBuilder();
        sb.append("=== ").append(algoName).append(" ===").append(NL);
        sb.append("Number of handling flights: ").append(results.size()).append(NL);
        if (algoName.contains("Emergency Added")) {
            sb.append("[EVENT] EMERGENCY injected").append(NL);
        }
        if (algoName.contains("RWY 1 CLOSED")) {
            sb.append("[EVENT] RUNWAY CLOSED: RWY-01").append(NL);
        } else if (algoName.contains("RWY 1 OPEN")) {
            sb.append("[EVENT] RUNWAY OPEN: RWY-01").append(NL);
        }
        if (algoName.contains("BAD WEATHER 1.5x")) {
            sb.append("[EVENT] BAD WEATHER (1.5x)").append(NL);
        } else if (algoName.contains("NORMAL WEATHER 1.0x")) {
            sb.append("[EVENT] NORMAL WEATHER (1.0x)").append(NL);
        }

        if (!validation.isValid()) {
            sb.append(NL).append("[WARNING ALERT!]:").append(NL);
            for (String msg : validation.getViolationMessages()) {
                sb.append("• ").append(msg).append(NL);
            }
        } else {
            sb.append("[OK] Absolutely 0 error of safe distance!").append(NL);
        }
        sb.append(NL).append("[FLIGHT STATUS]:").append(NL);
        for (FlightRequest f : results) {
            String marker = f.getStatus() == FlightRequest.FlightStatus.REJECTED ? "[X]"
                    : f.getStatus() == FlightRequest.FlightStatus.COMPLETED ? "[OK]" : "[ ]";
            sb.append(marker).append(' ').append(f.getFlightId()).append(": ")
                    .append(f.getStatus());
            if (f.getStatus() == FlightRequest.FlightStatus.SCHEDULED) {
                sb.append(" at ").append(f.getAssignedRunwayId()).append(" ")
                        .append(f.getScheduledTime()).append('s');
            }
            if (f.getPriority() == FlightRequest.Priority.EMERGENCY) sb.append(" (EMERGENCY)");
            sb.append(NL);
            if (f.getStatus() == FlightRequest.FlightStatus.REJECTED) {
                sb.append("    Rejected (no available slot within max delay)").append(NL);
            } else if (f.getDelay() > 0) {
                sb.append("    Delay: ").append(f.getDelay()).append("s").append(NL);
            }
        }
        logArea.setText(sb.toString());
        logArea.setCaretPosition(0);
        revalidate();
        repaint();
    }
}
