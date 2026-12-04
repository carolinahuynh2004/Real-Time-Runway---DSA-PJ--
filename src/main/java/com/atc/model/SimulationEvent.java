package com.atc.model;

public class SimulationEvent{
    public enum EventType{NEW_FLIGHT, EMERGENCY_INJECT, RUNWAY_TOGGLE, WEATHER_CHANGE}

    private final int eventTime;
    private final EventType type;
    private final FlightRequest flightRequest;
    private final String targetRunwayId;
    private final boolean runwayState;

    public SimulationEvent(int eventTime, EventType type, FlightRequest flightRequest){
        this(eventTime, type, flightRequest, null, true);
    }
    public SimulationEvent(int eventTime, EventType type, String targetRunwayId, boolean runwayState){
        this(eventTime, type, null, targetRunwayId, runwayState);
    }
    private SimulationEvent(int eventTime, EventType type, FlightRequest flightRequest, String targetRunwayId, boolean runwayState){
        this.eventTime = eventTime;
        this.type = type;
        this.flightRequest = flightRequest;
        this.targetRunwayId = targetRunwayId;
        this.runwayState = runwayState; 
    }
    public int getEventTime(){
        return eventTime;
    }
    public EventType getType(){
        return type;
    }
    public FlightRequest getFlightRequest(){
        return flightRequest;
    }
    public String getTargetRunwayId(){
        return targetRunwayId;
    }
    public boolean isRunwayState(){
        return runwayState;
    }
}