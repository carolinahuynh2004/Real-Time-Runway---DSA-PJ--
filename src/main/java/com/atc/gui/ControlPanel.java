package com.atc.gui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionListener;

public class ControlPanel extends JPanel {
    private final JButton btnGenerate = new JButton("1. Loadings (50 flights)");
    private final JButton btnRunBaseline = new JButton("2. Run Baseline (FIFO)");
    private final JButton btnRunDynamic = new JButton("3. Run Dynamic DSA");
    private final JButton btnInjectEmergency = new JButton("Inject Emergency");
    private final JButton btnToggleRunway = new JButton("<html><div style='text-align:center'>Close/Open<br>Runway 1</div></html>");
    private final JButton btnToggleWeather = new JButton("<html><div style='text-align:center'>Change<br>Bad Weather</div></html>");
    private final JButton btnReset = new JButton("Reset System");
    private final JButton btnPlayPause = new JButton("Pause");
    private final JButton btnSpeed = new JButton("Speed: Slow");
    private final JButton btnFifoMode = new JButton("FIFO: Real-Time");

    // High-contrast color palette
    private static final Color BG_PRIMARY   = new Color(30, 41, 59);   // #1E293B slate-800 (dark bg, white text)
    private static final Color FG_PRIMARY   = Color.WHITE;
    private static final Color BG_SUCCESS   = new Color(34, 197, 94);  // #22C55E green-500
    private static final Color FG_SUCCESS   = Color.BLACK;
    private static final Color BG_DANGER    = new Color(239, 68, 68);  // #EF4444 red-500
    private static final Color FG_DANGER    = Color.WHITE;
    private static final Color BG_WARNING   = new Color(245, 158, 11); // #F59E0B amber-500
    private static final Color FG_WARNING   = Color.BLACK;
    private static final Color BG_SECONDARY = new Color(71, 85, 105);  // #475569 slate-600
    private static final Color FG_SECONDARY = Color.WHITE;
    private static final Color BG_INFO      = new Color(6, 182, 212);  // #06B6D4 cyan-500
    private static final Color FG_INFO      = Color.WHITE;
    private static final Color BG_FIFO      = new Color(139, 92, 246); // #8B5CF6 violet-500
    private static final Color FG_FIFO      = Color.WHITE;

    public ControlPanel() {
        // FlowLayout with center alignment; buttons wrap naturally if window is narrow
        setLayout(new FlowLayout(FlowLayout.CENTER, 10, 8));
        // generous bottom padding so buttons are never cut off at the window edge
        setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(2, 0, 0, 0, new Color(148, 163, 184)), // top separator line
            BorderFactory.createEmptyBorder(12, 10, 16, 10)));                     // extra bottom padding
        setBackground(new Color(241, 245, 249)); // light gray panel background

        configureButton(btnGenerate, BG_PRIMARY, FG_PRIMARY, new Font("SansSerif", Font.BOLD, 13), new Dimension(180, 40));
        configureButton(btnRunBaseline, BG_SECONDARY, FG_SECONDARY, new Font("SansSerif", Font.PLAIN, 13), new Dimension(180, 40));
        configureButton(btnRunDynamic, BG_SUCCESS, FG_SUCCESS, new Font("SansSerif", Font.BOLD, 13), new Dimension(180, 40));
        configureButton(btnInjectEmergency, BG_DANGER, FG_DANGER, new Font("SansSerif", Font.BOLD, 13), new Dimension(180, 40));
        configureButton(btnToggleRunway, BG_WARNING, FG_WARNING, new Font("SansSerif", Font.PLAIN, 12), new Dimension(130, 52));
        configureButton(btnToggleWeather, BG_WARNING, FG_WARNING, new Font("SansSerif", Font.PLAIN, 12), new Dimension(130, 52));
        configureButton(btnReset, BG_SECONDARY, FG_SECONDARY, new Font("SansSerif", Font.PLAIN, 13), new Dimension(140, 40));
        configureButton(btnPlayPause, BG_INFO, FG_INFO, new Font("SansSerif", Font.BOLD, 12), new Dimension(110, 40));
        configureButton(btnSpeed, BG_INFO, FG_INFO, new Font("SansSerif", Font.PLAIN, 12), new Dimension(110, 40));
        configureButton(btnFifoMode, BG_FIFO, FG_FIFO, new Font("SansSerif", Font.BOLD, 12), new Dimension(130, 40));

        add(btnGenerate);
        add(btnRunBaseline);
        add(btnRunDynamic);
        add(btnInjectEmergency);
        add(btnToggleRunway);
        add(btnToggleWeather);
        add(btnReset);
        add(btnPlayPause);
        add(btnSpeed);
        add(btnFifoMode);
    }

    @Override
    public Dimension getPreferredSize() {
        // Ensure enough height for 2-3 rows of wrapped buttons so nothing is cut off at bottom
        Dimension base = super.getPreferredSize();
        return new Dimension(Math.max(base.width, 1200), 165);
    }

    @Override
    public Dimension getMinimumSize() {
        return new Dimension(1100, 165);
    }

    private void configureButton(JButton btn, Color bg, Color fg, Font font, Dimension size) {
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setFont(font);
        btn.setFocusPainted(false);
        btn.setPreferredSize(size);
        btn.setMinimumSize(size);
        btn.setMaximumSize(size);
        btn.setBorderPainted(true);
        btn.setBorder(BorderFactory.createLineBorder(bg.darker(), 1));
        btn.setOpaque(true);
    }

    public void setGenerateAction(ActionListener al) {
        btnGenerate.addActionListener(al);
    }

    public void setRunBaselineAction(ActionListener al) {
        btnRunBaseline.addActionListener(al);
    }

    public void setRunDynamicAction(ActionListener al) {
        btnRunDynamic.addActionListener(al);
    }

    public void setInjectEmergencyAction(ActionListener al) {
        btnInjectEmergency.addActionListener(al);
    }

    public void setToggleRunwayAction(ActionListener al) {
        btnToggleRunway.addActionListener(al);
    }

    public void setToggleWeatherAction(ActionListener al) {
        btnToggleWeather.addActionListener(al);
    }

    public void setResetAction(ActionListener al) {
        btnReset.addActionListener(al);
    }

    public void setPlayPauseAction(ActionListener al) {
        btnPlayPause.addActionListener(al);
    }

    public void setSpeedAction(ActionListener al) {
        btnSpeed.addActionListener(al);
    }

    public void setFifoModeAction(ActionListener al) {
        btnFifoMode.addActionListener(al);
    }

    public void setPlayPauseText(String text) {
        btnPlayPause.setText(text);
    }

    public void setSpeedText(String text) {
        btnSpeed.setText(text);
    }

    public void setFifoModeText(String text) {
        btnFifoMode.setText(text);
    }

    public void setToggleRunwayText(String text) {
        btnToggleRunway.setText("<html><div style='text-align:center'>" + text + "</div></html>");
    }

    public void setToggleWeatherText(String text) {
        btnToggleWeather.setText("<html><div style='text-align:center'>" + text + "</div></html>");
    }
}
