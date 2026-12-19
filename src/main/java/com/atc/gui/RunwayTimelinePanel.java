package com.atc.gui;

import com.atc.model.FlightRequest;
import com.atc.model.Runway;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.awt.Rectangle;
import java.util.Comparator;

public class RunwayTimelinePanel extends JPanel {
    private List<Runway> runways = new ArrayList<>();
    private List<FlightRequest> scheduledFlights = new ArrayList<>();
    private static final int ROW_HEIGHT = 70;

    // FIFO sequential mode
    private boolean sequentialFifoMode = false;
    private int currentFifoIndex = 0;
    private final Map<FlightRequest, Integer> sequentialDisplayTimes = new HashMap<>();

    // Store animated block bounds for hover/tooltip detection
    private final Map<Rectangle, FlightRequest> flightTagBounds = new HashMap<>();

    // Current simulation time (set from MainFrame timer)
    private double simTime = 0.0;

    // High-contrast light mode colors
    private static final Color BG_COLOR       = Color.WHITE;
    private static final Color TEXT_COLOR     = new Color(15, 23, 42);      // slate-900
    private static final Color RUNWAY_BG      = new Color(241, 245, 249);   // slate-100
    private static final Color RUNWAY_CLOSED  = new Color(148, 163, 184);   // slate-400
    private static final Color RUNWAY_BORDER  = new Color(203, 213, 225);   // slate-300
    private static final Color QUEUE_BORDER   = new Color(148, 163, 184);   // slate-400
    private static final Color QUEUE_ACTIVE   = new Color(37, 99, 235);     // blue-600
    private static final Color QUEUE_DONE     = new Color(71, 85, 105);     // slate-600

    // Fixed runway geometry (in pixels)
    private static final int RUNWAY_START_X = 100;   // left edge of runway bar (0%)
    private static final int RUNWAY_PADDING_RIGHT = 20; // right margin
    private static final int TIME_HEADER_HEIGHT = 58;
    private static final int SLOT_WIDTH = 96;
    private static final int SLOT_GAP = 8;
    private static final int APPROACH_LEAD_TIME = 8;

    public RunwayTimelinePanel() {
        setBackground(BG_COLOR);
        setPreferredSize(new Dimension(1200, 300));

        // Hover tooltip
        addMouseListener(new MouseAdapter() {
            @Override public void mouseExited(MouseEvent e) { setToolTipText(null); }
        });
        addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                for (Map.Entry<Rectangle, FlightRequest> entry : flightTagBounds.entrySet()) {
                    if (entry.getKey().contains(e.getPoint())) {
                        FlightRequest f = entry.getValue();
                        setToolTipText("<html><b>" + f.getFlightId() + "</b><br>Runway: " + f.getAssignedRunwayId() +
                                "<br>Scheduled: " + f.getScheduledTime() + "s<br>Delay: " + f.getDelay() +
                                "s<br>Priority: " + f.getPriority() + "</html>");
                        return;
                    }
                }
                setToolTipText(null);
            }
        });
    }

    /** Called by MainFrame timer to advance simulation time */
    public void setSimTime(double t) {
        this.simTime = t;
        for (FlightRequest flight : scheduledFlights) {
            if (flight.getStatus() == FlightRequest.FlightStatus.SCHEDULED
                    && flight.getAssignedRunwayId() != null && simTime >= getLaneEndTime(flight)) {
                flight.setStatus(FlightRequest.FlightStatus.COMPLETED);
            }
        }
        advanceFifoIndex();
    }

    /** Advance to next flight in FIFO queue when current flight completes */
    private void advanceFifoIndex() {
        List<FlightRequest> fifoList = getFifoOrderedList();
        while (currentFifoIndex < fifoList.size()) {
            FlightRequest current = fifoList.get(currentFifoIndex);
            if (isSchedulable(current) && simTime < getLaneEndTime(current)) break;
            currentFifoIndex++;
        }
    }

    /** Get all results in the exact processing order returned by the scheduler. */
    private List<FlightRequest> getFifoOrderedList() {
        // Scheduler results retain the exact order in which requests were processed.
        return new ArrayList<>(scheduledFlights);
    }

    private boolean isSchedulable(FlightRequest flight) {
        return flight.getStatus() == FlightRequest.FlightStatus.SCHEDULED
                && flight.getAssignedRunwayId() != null;
    }

    private double getLaneStartTime(FlightRequest flight) {
        // In step-by-step mode this uses the queue-ordered display time.
        return getDisplayScheduledTime(flight) - APPROACH_LEAD_TIME;
    }

    private double getLaneEndTime(FlightRequest flight) {
        return getDisplayScheduledTime(flight) + getOccupancyTime(flight);
    }


    public void setSequentialFifoMode(boolean mode) {
        this.sequentialFifoMode = mode;
        rebuildSequentialDisplayTimes();
        if (!mode) {
            currentFifoIndex = 0;
        }
        repaint();
    }

    public void resetFifoIndex() {
        this.currentFifoIndex = 0;
        repaint();
    }

    /** Check if all flights in FIFO queue have been processed */
    public boolean isFifoQueueComplete() {
        for (FlightRequest flight : scheduledFlights) {
            if (flight.getStatus() == FlightRequest.FlightStatus.SCHEDULED
                    && flight.getAssignedRunwayId() != null && simTime < getLaneEndTime(flight)) return false;
        }
        return true;
    }

    public FlightRequest getInProgressFlight() {
        for (FlightRequest flight : getFifoOrderedList()) {
            if (isApproachingOrActive(flight)) return flight;
        }
        return null;
    }

    /** Flights that have entered approach or are currently using a runway. */
    public List<FlightRequest> getInProgressFlights() {
        List<FlightRequest> active = new ArrayList<>();
        for (FlightRequest flight : getFifoOrderedList()) {
            if (isApproachingOrActive(flight)) active.add(flight);
        }
        return active;
    }

    public int getLatestActiveEndTime() {
        int latestEnd = Integer.MIN_VALUE;
        for (FlightRequest flight : getFifoOrderedList()) {
            if (isApproachingOrActive(flight)) {
                latestEnd = Math.max(latestEnd, flight.getScheduledTime() + getOccupancyTime(flight));
            }
        }
        return latestEnd;
    }

    public boolean hasFlightEnded(String flightId) {
        for (FlightRequest flight : scheduledFlights) {
            if (flightId.equals(flight.getFlightId())) {
                return isSchedulable(flight) && simTime >= getLaneEndTime(flight);
            }
        }
        return false;
    }

    /** Scroll the containing viewport to the requested flight in the queue. */
    public void revealFlightInQueue(String flightId) {
        List<FlightRequest> queue = getFifoOrderedList();
        for (int i = 0; i < queue.size(); i++) {
            if (flightId.equals(queue.get(i).getFlightId())) {
                int queueY = TIME_HEADER_HEIGHT + runways.size() * ROW_HEIGHT + 30;
                int itemX = 100 + i * (60 + 8);
                scrollRectToVisible(new Rectangle(itemX, queueY - 20, 60, 30));
                repaint();
                return;
            }
        }
    }

    public void updateTimeline(List<Runway> runways, List<FlightRequest> scheduledFlights) {
        this.runways = (runways != null) ? runways : new ArrayList<>();
        this.scheduledFlights = (scheduledFlights != null) ? scheduledFlights : new ArrayList<>();
        rebuildSequentialDisplayTimes();
        this.currentFifoIndex = Math.min(this.currentFifoIndex, getFifoOrderedList().size());
        setPreferredSize(new Dimension(calculatePreferredWidth(), 300));
        flightTagBounds.clear();
        revalidate();
        repaint();
    }

    /** Build queue-ordered display times for the optional step-by-step animation. */
    private void rebuildSequentialDisplayTimes() {
        sequentialDisplayTimes.clear();
        if (!sequentialFifoMode) return;

        FlightRequest previous = null;
        int previousDisplayTime = 0;
        for (FlightRequest flight : scheduledFlights) {
            if (!isSchedulable(flight)) continue;
            int displayTime = flight.getScheduledTime();
            if (previous != null) {
                displayTime = Math.max(displayTime,
                        previousDisplayTime + getOccupancyTime(previous) + APPROACH_LEAD_TIME);
            }
            sequentialDisplayTimes.put(flight, displayTime);
            previous = flight;
            previousDisplayTime = displayTime;
        }
    }

    private int getDisplayScheduledTime(FlightRequest flight) {
        return sequentialFifoMode
                ? sequentialDisplayTimes.getOrDefault(flight, flight.getScheduledTime())
                : flight.getScheduledTime();
    }

    private int calculatePreferredWidth() {
        double minTime = getMinStartTime();
        double timeSpan = Math.max(1.0, getMaxEndTime() - minTime);
        int largestLane = 0;
        for (Runway runway : runways) {
            int laneCount = 0;
            for (FlightRequest flight : scheduledFlights) {
                if (flight.getStatus() == FlightRequest.FlightStatus.SCHEDULED
                        && runway.getRunwayId().equals(flight.getAssignedRunwayId())) laneCount++;
            }
            largestLane = Math.max(largestLane, laneCount);
        }
        int timeWidth = (int) Math.ceil(timeSpan * 5.0) + 220;
        int laneWidth = largestLane * (SLOT_WIDTH + SLOT_GAP) + 220;
        int queueWidth = 120 + getFifoOrderedList().size() * 68;
        return Math.max(1200, Math.max(timeWidth, Math.max(laneWidth, queueWidth)));
    }

    /** Return the earliest scheduled start time across all flights (0 if none) */
    public double getMinStartTime() {
        double min = Double.MAX_VALUE;
        for (FlightRequest f : scheduledFlights) {
            if (f.getStatus() == FlightRequest.FlightStatus.SCHEDULED && f.getAssignedRunwayId() != null) {
                min = Math.min(min, (double) getDisplayScheduledTime(f));
            }
        }
        return (min == Double.MAX_VALUE) ? 0.0 : min;
    }

    /** Return the latest animation end time across all flights (0 if none) */
    public double getMaxEndTime() {
        double max = 0.0;
        for (FlightRequest f : scheduledFlights) {
            if (f.getStatus() == FlightRequest.FlightStatus.SCHEDULED && f.getAssignedRunwayId() != null) {
                max = Math.max(max, (double) getAnimEnd(f));
            }
        }
        return max;
    }

    /** Compute runway occupancy time based on aircraft type (seconds) */
    private int getOccupancyTime(FlightRequest f) {
        switch (f.getAircraftType()) {
            case LIGHT:   return 23;
            case MEDIUM:  return 30;
            case HEAVY:   return 45;
            default:      return 30;
        }
    }

    /** Animation start time uses the actual or queue-ordered display time. */
    private int getAnimStart(FlightRequest f) {
        return getDisplayScheduledTime(f);
    }

    /** Animation end time = animStart + occupancy */
    private int getAnimEnd(FlightRequest f) {
        return getAnimStart(f) + getOccupancyTime(f);
    }

    /** Compute progress (0.0 to <1.0) for a visible flight */
    private float getProgress(FlightRequest f) {
        int animStart = getAnimStart(f);
        int animEnd = getAnimEnd(f);
        float progress = (float) ((simTime - animStart) / (double) (animEnd - animStart));
        return Math.max(0.0f, Math.min(0.999f, progress));
    }

    /** Get block color based on priority */
    private Color getBlockColor(FlightRequest f) {
        switch (f.getPriority()) {
            case EMERGENCY:   return new Color(239, 68, 68);   // red-500
            case HIGH_CONNECT: return new Color(245, 158, 11); // amber-500
            default:          return new Color(34, 197, 94);   // green-500
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        setBackground(BG_COLOR);
        final int startY = TIME_HEADER_HEIGHT;
        final int availableRunwayWidth = Math.max(1, getWidth() - RUNWAY_PADDING_RIGHT - RUNWAY_START_X);
        final int runwayEndX = RUNWAY_START_X + availableRunwayWidth / 2;
        final int runwayWidth = Math.max(1, runwayEndX - RUNWAY_START_X);
        final double minTime = getMinStartTime();
        final double maxTime = Math.max(minTime + 1.0, getMaxEndTime());

        // Header carries the clock and active-flight state, separate from runway blocks.
        g2.setFont(new Font("SansSerif", Font.BOLD, 12));
        g2.setColor(TEXT_COLOR);
        String timeLabel = "simTime " + String.format("%.1f", simTime) + "s";
        g2.drawString(timeLabel, 20, 18);
        drawActiveStatus(g2, 20, 42, getWidth() - 40);

        for (int i = 0; i < runways.size(); i++) {
            Runway r = runways.get(i);
            int y = startY + i * ROW_HEIGHT;
            g2.setColor(TEXT_COLOR);
            g2.setFont(new Font("SansSerif", Font.BOLD, 14));
            g2.drawString(r.getRunwayId(), 20, y + 35);
            FontMetrics runwayLabelMetrics = g2.getFontMetrics();
            g2.setColor(r.isAvailable() ? new Color(22, 101, 52) : new Color(185, 28, 28));
            g2.setFont(new Font("SansSerif", Font.BOLD, 10));
            String status = r.isAvailable() ? "OPEN" : "CLOSED";
            int statusX = 24 + runwayLabelMetrics.stringWidth(r.getRunwayId());
            if (!r.isAvailable()) {
                FontMetrics statusMetrics = g2.getFontMetrics();
                int badgeWidth = statusMetrics.stringWidth(status) + 10;
                g2.setColor(new Color(254, 226, 226));
                g2.fillRoundRect(statusX - 4, y + 20, badgeWidth, 20, 6, 6);
                g2.setColor(new Color(185, 28, 28));
            }
            g2.drawString(status, statusX, y + 35);
            if (r.isAvailable()) {
                g2.setColor(RUNWAY_BG);
            } else {
                g2.setColor(RUNWAY_CLOSED);
            }
            g2.fillRect(RUNWAY_START_X, y + 10, runwayEndX - RUNWAY_START_X, 40);
            g2.setColor(RUNWAY_BORDER);
            g2.drawRect(RUNWAY_START_X, y + 10, runwayEndX - RUNWAY_START_X, 40);
            if (!r.isAvailable()) {
                g2.setColor(new Color(100, 116, 139));
                for (int x = RUNWAY_START_X - 40; x < runwayEndX; x += 16) {
                    g2.drawLine(x, y + 50, x + 40, y + 10);
                }
            }
        }

        flightTagBounds.clear();
        drawMovingFlights(g2, startY, runwayWidth);

        List<FlightRequest> fifoList = getFifoOrderedList();
        FontMetrics fm = g2.getFontMetrics(new Font("SansSerif", Font.BOLD, 9));
        drawFifoQueueBar(g2, fm, fifoList, startY + runways.size() * ROW_HEIGHT + 30);
    }

    private boolean isApproachingOrActive(FlightRequest flight) {
        return isSchedulable(flight)
                && simTime >= getLaneStartTime(flight)
                && simTime < getLaneEndTime(flight);
    }

    private void drawMovingFlights(Graphics2D g2, int startY, int runwayWidth) {
        List<FlightRequest> queue = getFifoOrderedList();
        for (int i = 0; i < queue.size(); i++) {
            FlightRequest flight = queue.get(i);
            if (sequentialFifoMode && i != currentFifoIndex) continue;
            if (!isApproachingOrActive(flight)) continue;
            int lane = getRunwayIndex(flight.getAssignedRunwayId());
            if (lane < 0) continue;

            double movementStart = getLaneStartTime(flight);
            double movementDuration = APPROACH_LEAD_TIME + getOccupancyTime(flight);
            double progress = Math.max(0.0, Math.min(1.0, (simTime - movementStart) / movementDuration));
            int movementWidth = Math.max(1, (runwayWidth - SLOT_WIDTH) / 2);
            int x = RUNWAY_START_X + (int) (progress * movementWidth);
            int y = startY + lane * ROW_HEIGHT + 12;
            Color color = getBlockColor(flight);
            g2.setColor(color);
            g2.fillRoundRect(x, y, SLOT_WIDTH, 36, 7, 7);
            g2.setColor(color.darker());
            g2.drawRoundRect(x, y, SLOT_WIDTH, 36, 7, 7);
            g2.setColor(new Color(255, 255, 255, 100));
            g2.fillRoundRect(x + 2, y + 29,
                    Math.max(1, (int) ((SLOT_WIDTH - 4) * progress)), 5, 3, 3);

            Graphics2D textGraphics = (Graphics2D) g2.create(x + 4, y + 2, SLOT_WIDTH - 8, 25);
            textGraphics.setFont(new Font("SansSerif", Font.BOLD, 10));
            textGraphics.setColor(Color.WHITE);
            textGraphics.drawString(clipText(flight.getFlightId(), textGraphics.getFontMetrics(), SLOT_WIDTH - 12), 0, 11);
            textGraphics.setFont(new Font("SansSerif", Font.PLAIN, 10));
            textGraphics.drawString(clipText(getDisplayScheduledTime(flight) + "s", textGraphics.getFontMetrics(), SLOT_WIDTH - 12), 0, 24);
            textGraphics.dispose();
            flightTagBounds.put(new Rectangle(x, y, SLOT_WIDTH, 36), flight);
        }
    }

    private Map<FlightRequest, Integer> computeSlotPositions(int runwayWidth, double minTime, double maxTime) {
        Map<FlightRequest, Integer> positions = new HashMap<>();
        for (int lane = 0; lane < runways.size(); lane++) {
            final String runwayId = runways.get(lane).getRunwayId();
            List<FlightRequest> laneFlights = new ArrayList<>();
            for (FlightRequest flight : scheduledFlights) {
                if (flight.getStatus() == FlightRequest.FlightStatus.SCHEDULED
                        && runwayId.equals(flight.getAssignedRunwayId())) laneFlights.add(flight);
            }
            laneFlights.sort(Comparator.comparingInt(FlightRequest::getScheduledTime));
            int previousRight = RUNWAY_START_X - SLOT_GAP;
            for (FlightRequest flight : laneFlights) {
                double ratio = (flight.getScheduledTime() - minTime) / (maxTime - minTime);
                int desiredX = RUNWAY_START_X + (int) (ratio * Math.max(1, runwayWidth - SLOT_WIDTH));
                int x = Math.max(desiredX, previousRight + SLOT_GAP);
                x = Math.min(x, getWidth() - RUNWAY_PADDING_RIGHT - SLOT_WIDTH);
                positions.put(flight, x);
                previousRight = x + SLOT_WIDTH;
            }
        }
        return positions;
    }

    private void drawScheduledSlot(Graphics2D g2, FlightRequest flight, int x, int startY) {
        int lane = getRunwayIndex(flight.getAssignedRunwayId());
        if (lane < 0) return;
        int y = startY + lane * ROW_HEIGHT + 12;
        boolean active = flight.getStatus() == FlightRequest.FlightStatus.SCHEDULED
                && simTime >= getDisplayScheduledTime(flight) - APPROACH_LEAD_TIME
                && simTime < getAnimEnd(flight);
        float progress = active && simTime >= flight.getScheduledTime() ? getProgress(flight) : 0f;
        Color base = active ? getBlockColor(flight) : new Color(226, 232, 240);
        g2.setColor(base);
        g2.fillRoundRect(x, y, SLOT_WIDTH, 36, 7, 7);
        g2.setColor(active ? base.darker() : new Color(100, 116, 139));
        g2.drawRoundRect(x, y, SLOT_WIDTH, 36, 7, 7);
        if (active && progress > 0f) {
            g2.setColor(new Color(255, 255, 255, 90));
            g2.fillRoundRect(x + 2, y + 29, Math.max(1, (int) ((SLOT_WIDTH - 4) * progress)), 5, 3, 3);
        }

        Graphics2D textGraphics = (Graphics2D) g2.create(x + 4, y + 2, SLOT_WIDTH - 8, 31);
        textGraphics.setFont(new Font("SansSerif", Font.BOLD, 10));
        textGraphics.setColor(active ? Color.WHITE : TEXT_COLOR);
        String id = flight.getFlightId();
        FontMetrics fm = textGraphics.getFontMetrics();
        textGraphics.drawString(clipText(id, fm, SLOT_WIDTH - 12), 0, 11);
        textGraphics.setFont(new Font("SansSerif", Font.PLAIN, 10));
        textGraphics.drawString(clipText(flight.getScheduledTime() + "s", textGraphics.getFontMetrics(), SLOT_WIDTH - 12), 0, 25);
        textGraphics.dispose();
        flightTagBounds.put(new Rectangle(x, y, SLOT_WIDTH, 36), flight);
    }

    private void drawActiveStatus(Graphics2D g2, int x, int baseline, int maxWidth) {
        List<FlightRequest> queue = getFifoOrderedList();
        g2.setFont(new Font("SansSerif", Font.BOLD, 11));
        g2.setColor(TEXT_COLOR);
        List<FlightRequest> activeFlights = new ArrayList<>();
        for (FlightRequest flight : queue) {
            if (isApproachingOrActive(flight)) activeFlights.add(flight);
        }
        if (activeFlights.isEmpty()) {
            g2.drawString("Flight status: no aircraft on approach or runway", x, baseline);
            return;
        }
        StringBuilder activeText = new StringBuilder("ACTIVE: ");
        for (int i = 0; i < activeFlights.size(); i++) {
            FlightRequest flight = activeFlights.get(i);
            String phase = simTime < getLaneStartTime(flight) + APPROACH_LEAD_TIME
                    ? "APPROACHING"
                    : (flight.getOperation() == FlightRequest.Operation.LANDING ? "LANDING" : "TAKEOFF");
            if (i > 0) activeText.append(" | ");
            activeText.append(flight.getFlightId()).append(" -> ").append(flight.getAssignedRunwayId())
                    .append(" [").append(phase).append("]");
        }
        String text = activeText.toString();
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(clipText(text, fm, maxWidth), x, baseline);
    }

    private String clipText(String text, FontMetrics fm, int maxWidth) {
        if (fm.stringWidth(text) <= maxWidth) return text;
        String clipped = text;
        while (!clipped.isEmpty() && fm.stringWidth(clipped + "...") > maxWidth) {
            clipped = clipped.substring(0, clipped.length() - 1);
        }
        return clipped + "...";
    }

    /** Draw the FIFO queue visualization bar */
    private void drawFifoQueueBar(Graphics2D g2, FontMetrics fm, List<FlightRequest> fifoList, int baseY) {
        int barY = baseY;
        int barHeight = 26;
        int itemWidth = 60;
        int itemGap = 8;
        int startX = 100;

        // Queue label
        g2.setColor(TEXT_COLOR);
        g2.setFont(new Font("SansSerif", Font.BOLD, 12));
        g2.drawString("FIFO Queue:", 20, barY + barHeight - 6);

        // Draw each flight in FIFO order
        for (int i = 0; i < fifoList.size(); i++) {
            FlightRequest f = fifoList.get(i);
            int itemX = startX + i * (itemWidth + itemGap);

            boolean isDone = f.getStatus() == FlightRequest.FlightStatus.COMPLETED;
            // Real-time mode can have several active runway flights; step-by-step
            // mode highlights only its current queue item.
            boolean isActive = sequentialFifoMode
                    ? i == currentFifoIndex && isApproachingOrActive(f)
                    : isApproachingOrActive(f);

            if (isDone) {
                g2.setColor(QUEUE_DONE);
            } else if (f.getPriority() == FlightRequest.Priority.HIGH_CONNECT) {
                g2.setColor(isActive ? new Color(245, 158, 11) : new Color(254, 243, 199));
            } else if (f.getPriority() == FlightRequest.Priority.EMERGENCY) {
                g2.setColor(isActive ? new Color(239, 68, 68) : new Color(254, 202, 202));
            } else if (isActive) {
                g2.setColor(QUEUE_ACTIVE);
            } else {
                g2.setColor(new Color(241, 245, 249));
            }

            g2.fillRoundRect(itemX, barY - barHeight + 6, itemWidth, barHeight, 6, 6);
            if (!isDone && f.getPriority() != FlightRequest.Priority.NORMAL) {
                g2.setColor(f.getPriority() == FlightRequest.Priority.EMERGENCY
                        ? new Color(239, 68, 68) : new Color(245, 158, 11));
                g2.fillRoundRect(itemX + 2, barY - barHeight + 8, 4, barHeight - 4, 3, 3);
            }

            if (isActive) {
                g2.setColor(QUEUE_ACTIVE);
                g2.setStroke(new BasicStroke(2));
            } else {
                g2.setColor(QUEUE_BORDER);
                g2.setStroke(new BasicStroke(1));
            }
            g2.drawRoundRect(itemX, barY - barHeight + 6, itemWidth, barHeight, 6, 6);
            g2.setStroke(new BasicStroke(1));

            boolean activeOnDarkBackground = isActive
                    && f.getPriority() != FlightRequest.Priority.HIGH_CONNECT;
            g2.setColor(isDone || activeOnDarkBackground ? Color.WHITE : TEXT_COLOR);
            g2.setFont(new Font("SansSerif", Font.BOLD, 9));
            String stepText = f.getStatus() == FlightRequest.FlightStatus.REJECTED
                    ? "[X]"
                    : (isDone ? "[OK]" : String.valueOf(i + 1));
            String flightShort = f.getFlightId().startsWith("EMG-")
                    ? f.getFlightId() : f.getFlightId().replace("FL-", "");
            String label = stepText + " " + flightShort;
            int textWidth = fm.stringWidth(label);
            g2.drawString(label, itemX + (itemWidth - textWidth) / 2, barY - barHeight + 6 + barHeight / 2 + 3);
        }
    }

    private int getRunwayIndex(String runwayId) {
        for (int i = 0; i < runways.size(); i++) {
            if (runways.get(i).getRunwayId().equals(runwayId))
                return i;
        }
        return -1;
    }
}
