package com.atc;

import com.atc.core.BaselineGreedyScheduler;
import com.atc.model.FlightRequest;
import com.atc.model.SeparationMatrix;
import com.atc.model.Runway;
import com.atc.verify.ScheduleValidator;
import org.junit.jupiter.api.Test;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
public class ScheduleValidatorTest{
    @Test 
    public void testBaselineGreddySchedulingHasZeroConflicts(){
        SeparationMatrix matrix = new SeparationMatrix();
        List<Runway> runways = List.of(new Runway("RWY-01"));

        List<FlightRequest> flights = List.of(
            new FlightRequest ("VN101", FlightRequest.AircraftType.HEAVY, FlightRequest.Operation.LANDING, 100, 300, FlightRequest.Priority.NORMAL),
            new FlightRequest ("VJ202", FlightRequest.AircraftType.LIGHT, FlightRequest.Operation.LANDING, 105, 300, FlightRequest.Priority.NORMAL),
            new FlightRequest ("QH203", FlightRequest.AircraftType.MEDIUM, FlightRequest.Operation.TAKEOFF, 110, 300, FlightRequest.Priority.NORMAL));

            BaselineGreedyScheduler scheduler = new BaselineGreedyScheduler();
            List<FlightRequest> result = scheduler.schedule(flights, runways, matrix);
            ScheduleValidator.ValidationResult validation = ScheduleValidator.validate(result, matrix);
            assertTrue(validation.isValid(), "Baseline scheduler must create a schedule with 0 conflicts!");
    }
}