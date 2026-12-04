package com.atc.model;
public class FlightRequest{
    public enum AircraftType{LIGHT, MEDIUM, HEAVY}
    public enum Operation{LANDING, TAKEOFF}
    public enum Priority{NORMAL, HIGH_CONNECT, EMERGENCY}
    public enum FlightStatus{QUEUED, SCHEDULED, COMPLETED, DELAYED, REJECTED, CANCELLED}

    private final String flightId;
    private final AircraftType aircraftType;
    private final Operation operation;
    private int targetTime;
    private final int maxDelay;
    private Priority priority;
    private FlightStatus status;

    private String assignedRunwayId;
    private int scheduledTime;

    public FlightRequest(String flightId, AircraftType aircraftType, Operation operation, int targetTime, int maxDelay, Priority priority){
        this.flightId = flightId;
        this.aircraftType = aircraftType;
        this.operation=operation;
        this.targetTime=targetTime;
        this.maxDelay = maxDelay;
        this.priority = priority;
        this.status = FlightStatus.QUEUED;
        this.scheduledTime = -1;
    }
//Get&Set
    public String getFlightId(){
        return flightId;
    }
    public AircraftType getAircraftType(){
        return aircraftType;
    }
    public Operation getOperation(){
        return operation;
    }
    public int getTargetTime(){
        return targetTime;
    }
    public void setTargetTime(int targetTime){
        this.targetTime=targetTime;
    }
    public int getMaxDelay(){
        return maxDelay;
    }
    public Priority getPriority(){
        return priority;
    }
    public void setPriority(Priority priority){
        this.priority=priority;
    }
    public FlightStatus getStatus(){
        return status;
    }
    public void setStatus(FlightStatus status){
        this.status = status;
    }
    public String getAssignedRunwayId(){
        return assignedRunwayId;
    }
    public void setAssignedRunwayId(String assignedRunwayId){
        this.assignedRunwayId = assignedRunwayId;
    }
    public int getScheduledTime(){
        return scheduledTime;
    }
    public void setScheduledTime(int scheduledTime){
        this.scheduledTime=scheduledTime;
    }
    public int getDelay(){
        return  (scheduledTime>=0) ? Math.max(0,scheduledTime - targetTime) : 0;
    }
}