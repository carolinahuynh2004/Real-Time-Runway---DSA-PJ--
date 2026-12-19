package com.atc.gui;

import com.atc.benchmark.ScenarioGenerator;
import com.atc.core.BaselineGreedyScheduler;
import com.atc.core.DynamicConflictScheduler;
import com.atc.core.RunwayScheduler;
import com.atc.model.FlightRequest;
import com.atc.model.Runway;
import com.atc.model.SeparationMatrix;
import com.atc.verify.ScheduleValidator;
import com.atc.verify.ScheduleValidator.ValidationResult;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class MainFrame extends JFrame{
    private List<Runway> runways;
    private List<FlightRequest> currentFlights;
    private SeparationMatrix matrix;
    private RunwayScheduler activeScheduler = new DynamicConflictScheduler();

    private final RunwayTimelinePanel timelinePanel;
    private final LiveEvidencePanel evidencePanel;
    private final ControlPanel controlPanel;

    // Unified color palette (high contrast, standard Swing)
    private static final Color HEADER_BG = new Color(30, 41, 59);      // #1E293B slate-800
    private static final Color HEADER_FG = Color.WHITE;

    // Simulation time & animation
    private double simTime = 0.0;
    private boolean simRunning = true;
    private double simSpeed = 0.04;          // sim units per tick — SLOW for easy observation
    private javax.swing.Timer simTimer;
    private boolean simFinished = false;

    // FIFO sequential mode
    private boolean fifoSequentialMode = false;
    private boolean badWeather = false;
    private int emergencySequence = 1;

    // Animation timing
    private static final int APPROACH_LEAD_TIME = 8;    // giây mô phỏng trước khi block vào runway

    public MainFrame() {
        setTitle("REAL-TIME RUNWAY DASHBOARD");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setMinimumSize(new Dimension(1000, 640));

        matrix = new SeparationMatrix();
        timelinePanel = new RunwayTimelinePanel();
        evidencePanel = new LiveEvidencePanel();
        controlPanel = new ControlPanel();

        setLayout(new BorderLayout(0, 5));

        //header — solid dark background, white bold text (high contrast)
        JLabel headerLabel = new JLabel("SYSTEM COORDINATED STREAMING / WING LANDING & REAL-TIME CONFLICT SOLVING SYSTEM", SwingConstants.CENTER);
        headerLabel.setFont(new Font("SansSerif", Font.BOLD, 17));
        headerLabel.setBorder(BorderFactory.createEmptyBorder(12, 10, 12, 10));
        headerLabel.setOpaque(true);
        headerLabel.setBackground(HEADER_BG);
        headerLabel.setForeground(HEADER_FG);
        add(headerLabel, BorderLayout.NORTH);

        //Timeline & evidence
        JScrollPane scrollTimeline = new JScrollPane(timelinePanel);
        scrollTimeline.setBorder(BorderFactory.createEmptyBorder());
        scrollTimeline.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scrollTimeline.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER);
        scrollTimeline.getHorizontalScrollBar().setUnitIncrement(48);
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, scrollTimeline, evidencePanel);
        splitPane.setDividerLocation(950);
        splitPane.setResizeWeight(0.7);
        splitPane.setBorder(null);
        splitPane.setOneTouchExpandable(true);
        add(splitPane, BorderLayout.CENTER);

        //controlpanel — add to SOUTH with enough space for wrapped buttons
        add(controlPanel, BorderLayout.SOUTH);

        // ---- Create animation timer BEFORE initData() so resetSimTime() won't NPE ----
        simTimer = new javax.swing.Timer(40, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (simRunning && !simFinished) {
                    simTime += simSpeed;
                    timelinePanel.setSimTime(simTime);
                    timelinePanel.repaint();

                    if (timelinePanel.isFifoQueueComplete()) {
                        simFinished = true;
                        simRunning = false;
                        controlPanel.setPlayPauseText("[Replay]");
                        timelinePanel.repaint();
                    }
                }
            }
        });

        setupEventHandlers();
        initData();

        // Start timer cleanly
        simTimer.start();

        // Chỉ dùng setSize (không pack) để kiểm soát chính xác kích thước cửa sổ, tránh bị cắt dưới
        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(1350, screen.width), Math.min(980, screen.height));
        setLocationRelativeTo(null);
    }

    private void initData(){
        runways = new ArrayList<>(List.of(new Runway("RWY-01"), new Runway("RWY-02")));
        emergencySequence = 1;
        badWeather = false;
        matrix.setWeatherMultiplier(1.0);
        controlPanel.setToggleRunwayText("Close Runway 1");
        controlPanel.setToggleWeatherText("Bad Weather 1.5x");
        // Auto-load sample flights on startup so timeline is not empty
        currentFlights = ScenarioGenerator.generateScenario(50, 0.0);
        timelinePanel.updateTimeline(runways, currentFlights);
        evidencePanel.updateMetrics("READY", currentFlights,
                new ValidationResult(true, new ArrayList<>()), 0.0, 0.0);
        // Reset simulation time — bắt đầu trước chuyến bay đầu tiên để thấy ngay máy bay tiếp cận
        resetSimTime();
    }

    /** Cleanly reset simulation state and restart Timer — called after every button action */
    private void resetSimTime(){
        if (simTimer != null && simTimer.isRunning()) {
            simTimer.stop();
        }

        simFinished = false;
        simRunning = true;
        simTime = 0.0;
        controlPanel.setPlayPauseText("[Pause]");
        controlPanel.setSpeedText("Speed: Slow");
        simSpeed = 0.04;

        // Bắt đầu simTime trước chuyến bay đầu tiên APPROACH_LEAD_TIME giây
        // để máy bay đầu tiên đã xuất hiện ở giai đoạn tiếp cận ngay khi reset
        double minStart = timelinePanel.getMinStartTime();
        if (minStart > 0) {
            simTime = minStart - APPROACH_LEAD_TIME;
        } else {
            simTime = 0.0;
        }

        timelinePanel.setSimTime(simTime);
        timelinePanel.resetFifoIndex();
        timelinePanel.repaint();

        // Restart timer cleanly
        simTimer.start();
    }

    private void setupEventHandlers(){
        controlPanel.setGenerateAction(e -> {
            currentFlights = ScenarioGenerator.generateScenario(50,0.0);
            timelinePanel.updateTimeline(runways, currentFlights);
            evidencePanel.updateMetrics("Loadings (50 flights)", currentFlights,
                    new ValidationResult(true, new ArrayList<>()), 0.0, 0.0);
            resetSimTime();
            // Move dialog after updates for "immediate" feel
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Successfully input 50 flights! "));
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
            List<FlightRequest> inProgress = timelinePanel.getInProgressFlights();
            int emergencyTarget = (int) Math.ceil(simTime);
            String emergencyId = String.format("EMG-%03d", emergencySequence++);
            FlightRequest emergency = new FlightRequest(emergencyId, FlightRequest.AircraftType.HEAVY,
                    FlightRequest.Operation.LANDING, emergencyTarget, 300, FlightRequest.Priority.EMERGENCY);
            for (FlightRequest active : inProgress) {
                int activeEnd = active.getScheduledTime() + getOccupancyTime(active);
                int clearance = matrix.getRequiredSeparation(active, emergency);
                emergencyTarget = Math.max(emergencyTarget, activeEnd + clearance);
            }
            emergency.setTargetTime(emergencyTarget);
            java.util.Set<String> activeIds = new java.util.HashSet<>();
            for (FlightRequest active : inProgress) activeIds.add(active.getFlightId());
            int insertAt = 0;
            for (int i = 0; i < currentFlights.size(); i++) {
                FlightRequest flight = currentFlights.get(i);
                if (flight.getStatus() == FlightRequest.FlightStatus.COMPLETED
                        || activeIds.contains(flight.getFlightId())) {
                    insertAt = i + 1;
                }
            }
            currentFlights.add(insertAt, emergency);

            // Put the emergency before flights that have not started; the scheduler
            // still chooses a runway and checks separation before assigning its slot.
            executeScheduler("Dynamic DSA (Emergency Added)", new DynamicConflictScheduler(), false);
            timelinePanel.revealFlightInQueue(emergencyId);
        });

        controlPanel.setToggleRunwayAction(e ->{
            if(!runways.isEmpty()){
                Runway r1 = runways.get(0);
                // The button applies the opposite of the current state: OPEN -> CLOSED, CLOSED -> OPEN.
                boolean nowClosed = r1.isAvailable();
                r1.setStatus(nowClosed ? Runway.RunwayStatus.CLOSED : Runway.RunwayStatus.OPEN);
                controlPanel.setToggleRunwayText(nowClosed ? "Open Runway 1" : "Close Runway 1");
                // Reflect the runway state immediately, even when there are no flights to reschedule.
                timelinePanel.updateTimeline(runways, currentFlights);

                String statusText = nowClosed ? "CLOSED" : "OPEN";
                String modeName = fifoSequentialMode ? "FIFO" : "Dynamic DSA";
                com.atc.core.RunwayScheduler scheduler = fifoSequentialMode ? new BaselineGreedyScheduler() : new DynamicConflictScheduler();
                executeScheduler(modeName + " (RWY 1 " + statusText + ")", scheduler, false);
            }
        });
        controlPanel.setToggleWeatherAction(e->{
            badWeather = !badWeather;
            matrix.setWeatherMultiplier(badWeather ? 1.5 : 1.0);
            controlPanel.setToggleWeatherText(badWeather ? "Normal Weather 1.0x" : "Bad Weather 1.5x");
            String modeName = fifoSequentialMode ? "FIFO" : "Dynamic DSA";
            com.atc.core.RunwayScheduler scheduler = fifoSequentialMode ? new BaselineGreedyScheduler() : new DynamicConflictScheduler();
            executeScheduler(modeName + (badWeather ? " (BAD WEATHER 1.5x)" : " (NORMAL WEATHER 1.0x)"), scheduler, false);
        });
        controlPanel.setResetAction(e->{
            matrix.setWeatherMultiplier(1.0);
            initData();
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Reset the entire system to original state!"));
        });

        // Play/Pause / Replay
        controlPanel.setPlayPauseAction(e -> {
            if (simFinished) {
                resetSimTime();
            } else {
                simRunning = !simRunning;
                controlPanel.setPlayPauseText(simRunning ? "[Pause]" : "[Play]");
            }
        });

        // Speed toggle
        controlPanel.setSpeedAction(e -> {
            if (simSpeed == 0.04) {
                simSpeed = 0.1;
                controlPanel.setSpeedText("Speed: Normal");
            } else if (simSpeed == 0.1) {
                simSpeed = 0.2;
                controlPanel.setSpeedText("Speed: Fast");
            } else {
                simSpeed = 0.04;
                controlPanel.setSpeedText("Speed: Slow");
            }
        });

        // FIFO sequential mode toggle
        controlPanel.setFifoModeAction(e -> {
            fifoSequentialMode = !fifoSequentialMode;
            timelinePanel.setSequentialFifoMode(fifoSequentialMode);
            timelinePanel.resetFifoIndex();
            controlPanel.setFifoModeText(fifoSequentialMode ? "FIFO: Step-by-Step" : "FIFO: Real-Time");
            resetSimTime();
        });
    }

    private void executeScheduler(String name, com.atc.core.RunwayScheduler scheduler){
        executeScheduler(name, scheduler, true);
    }

    private void executeScheduler(String name, com.atc.core.RunwayScheduler scheduler, boolean restartSimulation){
        if(currentFlights.isEmpty()){
            JOptionPane.showMessageDialog(this, "List of empty flights!");
            return;
        }
        activeScheduler = scheduler;
        List<FlightRequest> flightsInProgress = restartSimulation
                ? new ArrayList<>() : timelinePanel.getInProgressFlights();
        java.util.Map<String, FlightRequest> fixedById = new java.util.HashMap<>();
        for (FlightRequest flight : flightsInProgress) fixedById.put(flight.getFlightId(), flight);
        List<FlightRequest> cloned = cloneFlights(currentFlights);
        List<FlightRequest> fixedFlights = new ArrayList<>();
        List<FlightRequest> toSchedule = new ArrayList<>();
        for (FlightRequest flight : cloned) {
            if (flight.getStatus() == FlightRequest.FlightStatus.COMPLETED
                    || fixedById.containsKey(flight.getFlightId())) {
                fixedFlights.add(flight);
            } else {
                // A previous schedule may have left stale assignments or a REJECTED
                // state. Recompute this flight from a clean request state.
                flight.setAssignedRunwayId(null);
                flight.setScheduledTime(-1);
                flight.setStatus(FlightRequest.FlightStatus.QUEUED);
                toSchedule.add(flight);
            }
        }
        if (!restartSimulation) {
            for (FlightRequest flight : toSchedule) {
                int safeTarget = Math.max(flight.getTargetTime(), (int) Math.ceil(simTime));
                for (FlightRequest active : flightsInProgress) {
                    int activeEnd = active.getScheduledTime() + getOccupancyTime(active);
                    int requiredGap = matrix.getRequiredSeparation(active, flight);
                    safeTarget = Math.max(safeTarget, activeEnd + requiredGap);
                }
                flight.setTargetTime(safeTarget);
            }
        }

        long startTime = System.nanoTime();
        List<FlightRequest> result = new ArrayList<>(fixedFlights);
        if (scheduler instanceof DynamicConflictScheduler) {
            result.addAll(((DynamicConflictScheduler) scheduler).schedule(
                    toSchedule, runways, matrix, fixedFlights));
        } else {
            result.addAll(scheduler.schedule(toSchedule, runways, matrix));
        }
        if (!flightsInProgress.isEmpty()) {
            for (FlightRequest updated : result) {
                FlightRequest fixed = fixedById.get(updated.getFlightId());
                if (fixed != null) {
                    // Preserve every aircraft already on approach or using a runway.
                    updated.setAssignedRunwayId(fixed.getAssignedRunwayId());
                    updated.setScheduledTime(fixed.getScheduledTime());
                    updated.setStatus(fixed.getStatus());
                }
            }
        }
        long endTime = System.nanoTime();

        double timeMs = (endTime - startTime)/ 1_000_000.0;

        long memoryUsed = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();
        double memMb = memoryUsed / (1024.0 * 1024.0);

        ValidationResult validation = ScheduleValidator.validate(result, matrix);
        result.sort(Comparator.comparingInt(flight -> {
            for (int i = 0; i < currentFlights.size(); i++)
                if (currentFlights.get(i).getFlightId().equals(flight.getFlightId())) return i;
            return Integer.MAX_VALUE;
        }));
        currentFlights = result;
        timelinePanel.updateTimeline(runways, currentFlights);
        evidencePanel.updateMetrics(name, result, validation, timeMs, memMb);

        // Ensure immediate UI refresh
        timelinePanel.revalidate();
        timelinePanel.repaint();
        evidencePanel.revalidate();
        evidencePanel.repaint();
        controlPanel.repaint();
        if (restartSimulation) resetSimTime();
    }

    private boolean removeLandedEmergencies() {
        return currentFlights.removeIf(flight ->
                flight.getPriority() == FlightRequest.Priority.EMERGENCY
                        && timelinePanel.hasFlightEnded(flight.getFlightId()));
    }

    private List<FlightRequest> cloneFlights(List<FlightRequest>list){
        List<FlightRequest> copy = new ArrayList<>();
        for(FlightRequest f : list){
            copy.add(new FlightRequest(f.getFlightId(), f.getAircraftType(), f.getOperation(),f.getTargetTime(), f.getMaxDelay(), f.getPriority()));
            FlightRequest c = copy.get(copy.size() - 1);
            c.setStatus(f.getStatus());
            c.setAssignedRunwayId(f.getAssignedRunwayId());
            c.setScheduledTime(f.getScheduledTime());
        }
        return copy;
    }

    private int getOccupancyTime(FlightRequest flight) {
        switch (flight.getAircraftType()) {
            case LIGHT: return 23;
            case MEDIUM: return 30;
g            case HEAVY: return 45;
            default: return 30;
        }
    }

    public static void main(String[]args){
        // Use standard Java Swing cross-platform look and feel (no external dependency)
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ex) {
            System.err.println("Look and feel not available: " + ex.getMessage());
        }
        SwingUtilities.invokeLater(()-> {
            MainFrame frame = new MainFrame();
            frame.setVisible(true);
        });
    }
}
