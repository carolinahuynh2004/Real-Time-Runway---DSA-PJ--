package com.atc.verify;

import com.atc.model.FlightRequest;
import com.atc.model.SeparationMatrix;
import java.util.*;

public class ScheduleValidator{
    public static class ValidationResult{
        private final boolean valid;
        private final List<String> violationMessages;

        public ValidationResult(boolean valid, List<String> violationMessages){
            this.valid = valid;
            this.violationMessages = violationMessages;
        }

        public boolean isValid(){
            return valid;
        }
        public List<String> getViolationMessages(){
            return violationMessages;
        }
    }
        //check coi co vi pham an toan hong?
        public static ValidationResult validate(List<FlightRequest> scheduledFlights, SeparationMatrix matrix){
            List<String> violations = new ArrayList<>();

            //phan loai chuyen bay theo duong bang
            Map<String, List<FlightRequest>> runwayMap = new HashMap<>();
            for(FlightRequest f : scheduledFlights){
                if(f.getStatus() == FlightRequest.FlightStatus.REJECTED || f.getAssignedRunwayId() == null){
                    continue; // bo qua cac chuyen bi tu choi
                }
                //kiem ra vi pham maxdelay
                if(f.getDelay() > f.getMaxDelay()){
                    violations.add(String.format("Flight %s exceed Max Delay allowed! (Late: %ds, Max: %ds)", f.getFlightId(), f.getDelay(), f.getMaxDelay()));
                }
                runwayMap.computeIfAbsent(f.getAssignedRunwayId(), k -> new ArrayList<>()).add(f);
            }
            for(Map.Entry<String, List<FlightRequest>> entry : runwayMap.entrySet()){
                String runwayId = entry.getKey();
                List<FlightRequest> flightsOnRunway = entry.getValue();

                //sap xep chuyen bay tren cung duong bang theo thoi gian tang dan
                flightsOnRunway.sort(Comparator.comparingInt(FlightRequest::getScheduledTime));

                for(int i =0; i< flightsOnRunway.size() -1; i++){
                    FlightRequest prev = flightsOnRunway.get(i);
                    FlightRequest next = flightsOnRunway.get(i+1);

                    int actualGap = next.getScheduledTime() - prev.getScheduledTime();
                    int requiredGap = matrix.getRequiredSeparation(prev, next);

                    if(actualGap < requiredGap){
                        violations.add(String.format("CONFLICT on the runway %s: Flight %s (%s) and flight %s (%s) are only %ds apart (Minimum Requirements: %ds)", runwayId, prev.getFlightId(), prev.getAircraftType(), next.getFlightId(), next.getAircraftType(), actualGap, requiredGap));
                    }
                }
            }
            return new ValidationResult(violations.isEmpty(), violations);
        }
    }