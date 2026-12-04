package com.atc.model;

public class ScheduledSlot{
    private final String runwayId;
    private final int startTime;
    private final int endTime;
    private final FlightRequest flightRequest;

    public ScheduledSlot(String runwayId, int startTime, int endTime, FlightRequest flightRequest){
        this.runwayId = runwayId;
        this.startTime = startTime;
        this.endTime = endTime;
        this.flightRequest = flightRequest;
    }
    public String getRunwayId(){
        return runwayId;
    }
    public int getStartTime(){
        return startTime;
    }
    public int getEndTime(){
        return endTime;
    }
    public FlightRequest getFlightRequest(){
        return flightRequest;
    }
}