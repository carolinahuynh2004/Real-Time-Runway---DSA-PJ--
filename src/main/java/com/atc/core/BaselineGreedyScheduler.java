package com.atc.core;

import com.atc.model.FlightRequest;
import com.atc.model.Runway;
import com.atc.model.SeparationMatrix;
import java.util.*;

public class BaselineGreedyScheduler implements RunwayScheduler{
    private static final int APPROACH_LEAD_TIME = 8;

    @Override 
    public List<FlightRequest> schedule(List<FlightRequest> flights, List<Runway> runways, SeparationMatrix matrix){
        if (runways.isEmpty() || flights.isEmpty())
            return flights;
        // FIFO follows the request order supplied by the queue, not target time.
        List<FlightRequest> orderedFlights = new ArrayList<>(flights);

        //luu lai thoi diem ket thuc gan nhat cua tung duong bang va chuyen bay tren duong bang do
        Map<String, Integer> runwayAvailableTime = new HashMap<>();
        Map<String, FlightRequest> lastFlightOnRunway = new HashMap<>();

        for(Runway r: runways){
            runwayAvailableTime.put(r.getRunwayId(),0);
        }
        int nextFifoTime = 0;
        FlightRequest previousScheduledFlight = null;
        for(FlightRequest f: orderedFlights){
            String bestRunwayId = null;
            int earliestScheduledTime = Integer.MAX_VALUE;

            //tim duong bang cho phep ha/cat canh som nhat thoa ma Separation Matrix
            for(Runway r : runways){
                if(!r.isAvailable())
                    continue;
            
                FlightRequest prevFlight = lastFlightOnRunway.get(r.getRunwayId());
                int minSeparation = (prevFlight !=null) ? matrix.getRequiredSeparation(prevFlight, f) : 0;

                // Across the whole FIFO, leave enough time for the previous flight
                // to clear the runway and for the next approach animation to begin.
                // Matrix separation remains enforced per runway below.
                int fifoSeparation = previousScheduledFlight == null ? 0
                        : getOccupancyTime(previousScheduledFlight) + APPROACH_LEAD_TIME;
                int earliestPossible = Math.max(nextFifoTime,
                        Math.max(f.getTargetTime(), runwayAvailableTime.get(r.getRunwayId()) + minSeparation));
                if (previousScheduledFlight != null) {
                    earliestPossible = Math.max(earliestPossible,
                            previousScheduledFlight.getScheduledTime() + fifoSeparation);
                }

                if(earliestPossible < earliestScheduledTime){
                    earliestScheduledTime = earliestPossible;
                    bestRunwayId = r.getRunwayId();
                }
            }
            // gan slot neu tim duoc duong bang hop le va ko vuot max delay
            if(bestRunwayId != null && (earliestScheduledTime - f.getTargetTime() <= f.getMaxDelay())){
                f.setAssignedRunwayId(bestRunwayId);
                f.setScheduledTime(earliestScheduledTime);
                f.setStatus(FlightRequest.FlightStatus.SCHEDULED);

                runwayAvailableTime.put(bestRunwayId, earliestScheduledTime);
                lastFlightOnRunway.put(bestRunwayId, f);
                previousScheduledFlight = f;
                nextFifoTime = earliestScheduledTime;
            }else{
                f.setStatus(FlightRequest.FlightStatus.REJECTED);
            }
        }
        // Preserve the caller's queue order for display.
        return flights;
    }

    private int getOccupancyTime(FlightRequest flight) {
        switch (flight.getAircraftType()) {
            case LIGHT: return 23;
            case MEDIUM: return 30;
            case HEAVY: return 45;
            default: return 30;
        }
    }
}
