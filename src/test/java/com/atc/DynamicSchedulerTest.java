package com.atc;

import com.atc.core.DynamicConflictScheduler;
import com.atc.model.Runway;
import com.atc.model.FlightRequest;
import com.atc.model.SeparationMatrix;
import com.atc.verify.ScheduleValidator;
import org.junit.jupiter.api.Test;

import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

public class DynamicSchedulerTest{
    @Test
    public void testEmergencyFlightIsPrioritized(){
        SeparationMatrix matrix = new SeparationMatrix();
        List<Runway> runways = List.of(new Runway("RWY-01"));

        //chuyen bay khan cap xuat hien sau BUT priority cao hon
        FlightRequest normalFlight = new FlightRequest("VN101", FlightRequest.AircraftType.HEAVY, FlightRequest.Operation.LANDING, 100, 300, FlightRequest.Priority.NORMAL);
        FlightRequest emergencyFlight = new FlightRequest("EMG999", FlightRequest.AircraftType.LIGHT, FlightRequest.Operation.LANDING, 105, 300, FlightRequest.Priority.EMERGENCY);

        DynamicConflictScheduler scheduler = new DynamicConflictScheduler();
        List<FlightRequest> result = scheduler.schedule(List.of(normalFlight, emergencyFlight), runways, matrix);
        //check 0 xung dot
        ScheduleValidator.ValidationResult validation = ScheduleValidator.validate(result, matrix);
        assertTrue(validation.isValid(), "Dynamic algorithm must create a 0 conflict flight schedule!");

        //check chuyen khan cap EMERGENCY co duoc cap slot truoc khong?
        FlightRequest scheduledEmergency = result.stream().filter(f -> f.getFlightId().equals("EMG999")).findFirst().get();
        assertEquals(105, scheduledEmergency.getScheduledTime(), "The emergency must be given the priority of assigning slots on target time!");
    }
}
