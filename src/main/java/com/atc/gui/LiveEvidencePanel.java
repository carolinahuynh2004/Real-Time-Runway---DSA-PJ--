package com.atc.gui;

import com.atc.model.FlightRequest;
import com.atc.verify.ScheduleValidator.ValidationResult;

import javax.swing.*;
import javax.swing.border.TitledBorder;

import java.awt.*;
import java.util.List;

public class LiveEvidencePanel extends JPanel{
    private final JLabel statusLabel = new JLabel("NOT RUNNING", SwingConstants.CENTER);
    private final JLabel totalDelayLabel = new JLabel("0 s");
    private final JLabel maxDelayLabel = new JLabel("0 s");
    private final JLabel executionTimeLabel = new JLabel("0.000 ms");
    private final JLabel memoryLabel = new JLabel("0.00 MB");
    private final JTextArea logArea = new JTextArea(10, 25);

    public LiveEvidencePanel(){
        setLayout(new BorderLayout(10,10));
        setPreferredSize(new Dimension(320,500));
        setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createEtchedBorder(), "LIVE EVIDENCE", TitledBorder.CENTER, TitledBorder.TOP, new Font("SansSerif", Font.BOLD, 12)));

        JPanel metricsPanel = new JPanel(new GridLayout(5, 2, 5, 8));
        metricsPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        statusLabel.setOpaque(true);
        statusLabel.setBackground(Color.LIGHT_GRAY);
        statusLabel.setFont(new Font("SansSerif", Font.BOLD,14));

        metricsPanel.add(new JLabel("Schedule Status:"));
        metricsPanel.add(totalDelayLabel);

        metricsPanel.add(new JLabel("Delay Total: "));
        metricsPanel.add(totalDelayLabel);

        metricsPanel.add(new JLabel("Maximum Delay: "));
        metricsPanel.add(maxDelayLabel);

        metricsPanel.add(new JLabel("Running Time:"));
        metricsPanel.add(executionTimeLabel);

        metricsPanel.add(new JLabel("RAM:"));
        metricsPanel.add(memoryLabel);

        add(metricsPanel, BorderLayout.NORTH);

        logArea.setEditable(false);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 11));
        JScrollPane scrollPane = new JScrollPane(logArea);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Incidents"));
        add(scrollPane, BorderLayout.CENTER);
    }
    public void updateMetrics(String algoName, List<FlightRequest> results, ValidationResult validation, double timeMs, double memoryMb){
        if(validation.isValid()){
            statusLabel.setText("YES (0 CONFLICT");
            statusLabel.setBackground(new Color(40, 167, 69));
            statusLabel.setForeground(Color.WHITE);
        }else{
            statusLabel.setText("NO(CONFLICT)");
            statusLabel.setBackground(new Color(220, 53, 69));
            statusLabel.setForeground(Color.WHITE);
        }
        int totalDelay = results.stream().mapToInt(FlightRequest::getDelay).sum();
        int maxDelay = results.stream().mapToInt(FlightRequest::getDelay).max().orElse(0);

        totalDelayLabel.setText(totalDelay + " s");
        maxDelayLabel.setText(maxDelay + " s");
        executionTimeLabel.setText(String.format("%.3f ms", timeMs));
        memoryLabel.setText(String.format("%.2f MB", memoryMb));

        StringBuilder sb = new StringBuilder();
        sb.append("=== ").append(algoName).append(" ===\\n");
        sb.append("Number of handling flights: ").append(results.size()).append("\\n");

        if (!validation.isValid()) {
            sb.append("\\n[WARNING ALERT!]:\\n");
            for (String msg : validation.getViolationMessages()) {
                sb.append("• ").append(msg).append("\\n");
            }
        }else{
            sb.append("✓ Absolutely 0 error of safe distance!\\n");
        }
        sb.append("\\n[LIST OF DELAYS/ REJECTED]:\\n");
        for (FlightRequest f : results) {
            if (f.getStatus() == FlightRequest.FlightStatus.REJECTED) {
                sb.append("❌ ").append(f.getFlightId()).append(": Rejected(Over Max Delay))\\n");
            }else if(f.getDelay()>0) {
                sb.append("⚠️ ").append(f.getFlightId()).append(": Trễ ").append(f.getDelay()).append("s\\n");
            }
        }
        logArea.setText(sb.toString());
    }
}
