package com.atc.core;

import com.atc.model.FlightRequest;
import com.atc.model.Runway;
import com.atc.model.SeparationMatrix;
import java.util.*;

public class DynamicConflictScheduler implements RunwayScheduler {
    @Override 
    public List<FlightRequest> schedule(List<FlightRequest> flights, List<Runway> runways, SeparationMatrix matrix){
        return schedule(flights, runways, matrix, Collections.emptyList());
    }

    /** Schedule new requests while preserving already fixed runway slots. */
    public List<FlightRequest> schedule(List<FlightRequest> flights, List<Runway> runways,
                                        SeparationMatrix matrix, List<FlightRequest> fixedFlights){
        if(runways.isEmpty() || flights.isEmpty())
            return flights;
        Map<String, Integer> inputOrder = new HashMap<>();
        for (int i = 0; i < flights.size(); i++) {
            inputOrder.put(flights.get(i).getFlightId(), i);
        }
        // 1.PriorityQueue(Min-Heap): Uu tien muc do khan cap (EMERGENCY>HIGH_CONNECT>NORMAL)
        // if at the same priority rank -> chuyen co TargetTime som hon, se duoc xu ly truoc
        PriorityQueue < FlightRequest> priorityQueue = new PriorityQueue<>((f1,f2)->{
            if (f1.getPriority() != f2.getPriority()){
                return Integer.compare(f2.getPriority().ordinal(), f1.getPriority().ordinal());
            }
            int targetOrder = Integer.compare(f1.getTargetTime(), f2.getTargetTime());
            if (targetOrder != 0) return targetOrder;
            return Integer.compare(inputOrder.get(f1.getFlightId()), inputOrder.get(f2.getFlightId()));
        }); 
        priorityQueue.addAll(flights);

        //2. TreeMap tren moi duong bang quan ly cac slot da cap phat(Key: ScheduledTime, Value: FlightRequest)
        Map<String, TreeMap<Integer, FlightRequest>> runwaySlots = new HashMap<>();
        for(Runway r : runways){
            runwaySlots.put(r.getRunwayId(), new TreeMap<>());
        }
        // Completed and already active flights still occupy a real slot in the
        // separation plan. Seed them so newly scheduled flights cannot overlap them.
        for (FlightRequest fixed : fixedFlights) {
            if (fixed.getAssignedRunwayId() == null || fixed.getScheduledTime() < 0) continue;
            TreeMap<Integer, FlightRequest> slots = runwaySlots.get(fixed.getAssignedRunwayId());
            if (slots != null) slots.put(fixed.getScheduledTime(), fixed);
        }
        List<FlightRequest> scheduledResults = new ArrayList<>();

        while(!priorityQueue.isEmpty()){
            FlightRequest currentFlight = priorityQueue.poll();

            String bestRunwayId = null;
            int bestScheduledTime = Integer.MAX_VALUE;

            //thu tung duong bang kha dung de tim slot thoi gian som nhat
            for(Runway r : runways){
                if(!r.isAvailable())
                    continue;
                TreeMap<Integer, FlightRequest> slots = runwaySlots.get(r.getRunwayId());
                int candidateTime = findEarliestFeasibleTime(currentFlight, slots, matrix);

                if(candidateTime < bestScheduledTime){
                    bestScheduledTime = candidateTime;
                    bestRunwayId = r.getRunwayId();
                }
            }
            //gan slot neu tim duoc duong bang phu hop & khong vuot qua max delay
            if(bestRunwayId != null && (bestScheduledTime - currentFlight.getTargetTime()<= currentFlight.getMaxDelay())){
                currentFlight.setAssignedRunwayId(bestRunwayId);
                currentFlight.setScheduledTime(bestScheduledTime);
                currentFlight.setStatus(FlightRequest.FlightStatus.SCHEDULED);

                runwaySlots.get(bestRunwayId).put(bestScheduledTime, currentFlight);
                scheduledResults.add(currentFlight);
            }else{
                currentFlight.setStatus(FlightRequest.FlightStatus.REJECTED);
                scheduledResults.add(currentFlight);
            }
        }
        // Keep the scheduler result in caller order. The GUI may build a separate
        // display order without mutating the input list or this result.
        scheduledResults.sort(Comparator.comparingInt(
                flight -> inputOrder.getOrDefault(flight.getFlightId(), Integer.MAX_VALUE)));
        return scheduledResults;
    }
    // tim thoi diem som nhat co the gan slot bang cach tra cuu 0(logN) tren TreeMap
    private int findEarliestFeasibleTime(FlightRequest flight, TreeMap<Integer, FlightRequest> slots, SeparationMatrix matrix){
        int candidateTime = flight.getTargetTime();

        while(true){
            boolean conflict = false;

            //check xung dot voi chuyen bay DANG TRUOC(floorENtry)
            Map.Entry<Integer, FlightRequest> prevEntry = slots.floorEntry(candidateTime);
            if(prevEntry != null){
                FlightRequest prevFlight = prevEntry.getValue();
                int requiredGap = matrix.getRequiredSeparation(prevFlight, flight);
                if(candidateTime - prevEntry.getKey() < requiredGap){
                    candidateTime = prevEntry.getKey() + requiredGap;
                    conflict = true;
                }
            }
            //check xung dot voi chuyen bay DANG SAU (ceilingEntry)
            Map.Entry<Integer, FlightRequest> nextEntry = slots.ceilingEntry(candidateTime);
            if(nextEntry != null){
                FlightRequest nextFlight = nextEntry.getValue();
                int requiredGap = matrix.getRequiredSeparation(flight, nextFlight);
                if(nextEntry.getKey() - candidateTime < requiredGap){
                    candidateTime = nextEntry.getKey() + matrix.getRequiredSeparation(nextFlight, flight);
                    conflict = true;
                }
            }
            if(!conflict){
                break; //tim duoc slot an toan
            }
        }
        return candidateTime;
    }
}
