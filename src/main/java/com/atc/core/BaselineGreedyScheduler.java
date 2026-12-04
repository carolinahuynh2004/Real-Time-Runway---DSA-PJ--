package com.atc.core;

import com.atc.model.FlightRequest;
import com.atc.model.Runway;
import com.atc.model.SeparationMatrix;
import java.util.*;

public class BaselineGreedyScheduler implements RunwayScheduler{

    @Override 
    public List<FlightRequest> schedule(List<FlightRequest> flights, List<Runway> runways, SeparationMatrix matrix){
        if (runways.isEmpty() || flights.isEmpty())
            return flights;
        //sap xep danh sach flight theo targettime tang dan(FIFO)
        List<FlightRequest> sortedFlights = new ArrayList<>(flights);
        sortedFlights.sort(Comparator.comparingInt(FlightRequest::getTargetTime));

        //luu lai thoi diem ket thuc gan nhat cua tung duong bang va chuyen bay tren duong bang do
        Map<String, Integer> runwayAvailableTime = new HashMap<>();
        Map<String, FlightRequest> lastFlightOnRunway = new HashMap<>();

        for(Runway r: runways){
            runwayAvailableTime.put(r.getRunwayId(),0);
        }
        for(FlightRequest f: sortedFlights){
            String bestRunwayId = null;
            int earliestScheduledTime = Integer.MAX_VALUE;

            //tim duong bang cho phep ha/cat canh som nhat thoa ma Separation Matrix
            for(Runway r : runways){
                if(!r.isAvailable())
                    continue;
            
                FlightRequest prevFlight = lastFlightOnRunway.get(r.getRunwayId());
                int minSeparation = (prevFlight !=null) ? matrix.getRequiredSeparation(prevFlight, f) : 0;

                int earliestPossible = Math.max(f.getTargetTime(), runwayAvailableTime.get(r.getRunwayId()) + minSeparation);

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
            }else{
                f.setStatus(FlightRequest.FlightStatus.REJECTED);
            }
        }
        return sortedFlights;
    }
}