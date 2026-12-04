package com.atc.gui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionListener;

public class ControlPanel extends JPanel {
    private final JButton btnGenerate = new JButton("1. Loadings (50 flights)");
    private final JButton btnRunBaseline = new JButton("2. Run Baseline (FIFO)");
    private final JButton btnRunDynamic = new JButton("3. Run Dynamic DSA");
    private final JButton btnInjectEmergency = new JButton("⚡ Inject Emergency");
    private final JButton btnToggleRunway = new JButton("⛔ Closing/Opening The Runway 1");
    private final JButton btnToggleWeather = new JButton("🌧️ Change bad weather");
    private final JButton btnReset = new JButton("🔄 Reset System");

    public ControlPanel(){
        setLayout(new GridLayout(1,7,5,5));
        setBorder(BorderFactory.createEmptyBorder(5,5,5,5));

        btnGenerate.setBackground(new Color(1,123,255));
        btnGenerate.setForeground(Color.BLACK);

        btnRunBaseline.setBackground(new Color(108,117,125));
        btnRunBaseline.setForeground(Color.WHITE);

        btnRunDynamic.setBackground(new Color(40,167,69));
        btnRunDynamic.setForeground(Color.BLACK);

        btnInjectEmergency.setBackground(new Color(220,53,69));
        btnInjectEmergency.setForeground(Color.WHITE);

        add(btnGenerate);
        add(btnRunBaseline);
        add(btnRunDynamic);
        add(btnInjectEmergency);
        add(btnToggleRunway);
        add(btnToggleWeather);
        add(btnReset);
    }
    public void setGenerateAction(ActionListener al){
        btnGenerate.addActionListener(al);
    }
    public void setRunBaselineAction(ActionListener al){
        btnRunBaseline.addActionListener(al);
    }
    public void setRunDynamicAction(ActionListener al){
        btnRunDynamic.addActionListener (al);
    }
    public void setInjectEmergencyAction(ActionListener al){
        btnInjectEmergency.addActionListener (al);
    }
    public void setToggleRunwayAction(ActionListener al){
        btnToggleRunway.addActionListener(al);
    }
    public void setToggleWeatherAction(ActionListener al){
        btnToggleWeather.addActionListener(al);
    }
    public void setResetAction(ActionListener al){
        btnReset.addActionListener(al);
    }
}