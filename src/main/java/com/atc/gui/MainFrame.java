package com.atc.gui;

import com.atc.benchmark.ScenarioGenerator;
import com.atc.core.BaselineGreedyScheduler;
import com.atc.core.DynamicConflictScheduler;
import com.atc.model.FlightRequest;
import com.atc.model.Runway;
import com.atc.model.SeparationMatrix;
import com.atc.verify.ScheduleValidator;
import com.atc.verify.ScheduleValidator.ValidationResult;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class MainFrame extends JFrame{
    private List<Runway> runways;
    private List<FlightRequest> currentFlights;
    private SeparationMatrix matrix;

    private final RunwayTimelinePanel timelinePanel;
    private final LiveEvidencePanel evidencePanel;
    private final ControlPanel controlPanel;

    public MainFrame() {
        setTitle("REAL-TIME RUNWAY DASHBOARD");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1280,720);
        setLocationRelativeTo(null);

        matrix = new SeparationMatrix();
        timelinePanel = new RunwayTimelinePanel();
        evidencePanel = new LiveEvidencePanel();
        controlPanel = new ControlPanel();

        setLayout(new BorderLayout());

        //header
        JLabel headerLabel = new JLabel("SYSTEM COORDINATED STREAMING/WING LANDING & REAL-TIME CONFLICT SOLVING SYSTEM", SwingConstants.CENTER);
        headerLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        headerLabel.setBorder(BorderFactory.createEmptyBorder(10,10,10,10));
        add(headerLabel, BorderLayout.NORTH);

        //Timeline & evidence
        JScrollPane scrollTimeline = new JScrollPane(timelinePanel);
        JSplitPane splitPane = new JSplitPane(JSplitPane. HORIZONTAL_SPLIT, scrollTimeline, evidencePanel);
        splitPane.setDividerLocation(920);
        add(splitPane, BorderLayout.CENTER);

        //controlpanel
        add(controlPanel, BorderLayout.SOUTH);
        setupEventHandlers();
        initData();
    }
    private void initData(){
        runways = new ArrayList<>(List.of(new Runway("RWY-01"), new Runway("RWY-02")));
        currentFlights = new ArrayList<>();
        timelinePanel.updateTimeline(runways, currentFlights);
    }
    private void setupEventHandlers(){
        controlPanel.setGenerateAction(e -> {
            currentFlights = ScenarioGenerator.generateScenario(50,0.05);
            timelinePanel.updateTimeline(runways, currentFlights);
            JOptionPane.showMessageDialog(this, "Successfully input 50 flights! ");
        });
        controlPanel.setRunBaselineAction(e ->
            executeScheduler("Baseline (FIFO)", new BaselineGreedyScheduler()));
        controlPanel.setRunDynamicAction(e ->
            executeScheduler("Dynamic DSA", new DynamicConflictScheduler()));
        controlPanel.setInjectEmergencyAction(e -> {
            if (currentFlights.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please input flight first!");
                return;
            }
            FlightRequest emergency = new FlightRequest("EMG-999", FlightRequest.AircraftType.HEAVY, FlightRequest.Operation.LANDING, 120, 300, FlightRequest.Priority.EMERGENCY);
            currentFlights.add(emergency);
            executeScheduler("Dynamic DSA (After input emergency flight)", new DynamicConflictScheduler());
        });

        controlPanel.setToggleRunwayAction(e ->{
            if(!runways.isEmpty()){
                Runway r1 = runways.get(0);
                r1.setStatus(r1.isAvailable() ? Runway.RunwayStatus.CLOSED : Runway.RunwayStatus.OPEN);
                executeScheduler("Dynamic DSA(AFTER CLOSE/OPEN RUNWAY)", new DynamicConflictScheduler());
            }
        });
        controlPanel.setToggleWeatherAction(e->{
            matrix.setWeatherMultiplier(1.5);// tang 50% khoang cach an toan khi thoi tiet xau
            executeScheduler("Dynamic DSA(BAD WEATHER 1.5X)", new DynamicConflictScheduler());
        });
        controlPanel.setResetAction(e->{
            matrix.setWeatherMultiplier(1.0);
            initData();
            evidencePanel.updateMetrics("NOT RUNNING", new ArrayList<>(), new ValidationResult(true, new ArrayList<>()),0,0);
            JOptionPane.showMessageDialog(this, "Reset the entire system to original state!");
        });
    }
    private void executeScheduler(String name, com.atc.core.RunwayScheduler scheduler){
        if(currentFlights.isEmpty()){
            JOptionPane.showMessageDialog(this, "List of empty flights!");
            return;
        }
        List<FlightRequest> cloned = cloneFlights(currentFlights);
        System.gc();
        long memBefore = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();
        long startTime = System.nanoTime();

        List<FlightRequest> result = scheduler.schedule(cloned, runways, matrix);
        long endTime = System.nanoTime();
        long memAfter = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();

        double timeMs = (endTime - startTime)/ 1_000_000.0;
        double memMb = Math.max(0, (memAfter - memBefore))/ (1024.0 * 1024.0);

        ValidationResult validation = ScheduleValidator.validate(result, matrix);
        timelinePanel.updateTimeline(runways, result);
        evidencePanel.updateMetrics(name, result, validation, timeMs, memMb);
    }
    private List<FlightRequest> cloneFlights(List<FlightRequest>list){
        List<FlightRequest> copy = new ArrayList<>();
        for(FlightRequest f : list){
            copy.add(new FlightRequest(f.getFlightId(), f.getAircraftType(), f.getOperation(),f.getTargetTime(), f.getMaxDelay(), f.getPriority()));
        }
        return copy;
    }
    public static void main(String[]args){
        SwingUtilities.invokeLater(()-> {
            MainFrame frame = new MainFrame();
            frame.setVisible(true);
        });
    }
}
