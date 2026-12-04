package com.atc.model;

public class Runway{
    public enum RunwayStatus{OPEN, CLOSED, DEGRADED_WEATHER}
    public enum RunwayMode{MIXED, ARRIVAL_ONLY, DEPARTURE_ONLY}

    private final String runwayId;
    private RunwayStatus status;
    private RunwayMode mode;

    public Runway(String runwayId){
        this(runwayId, RunwayStatus.OPEN, RunwayMode.MIXED);
    }

    public Runway(String runwayId, RunwayStatus status, RunwayMode mode){
        this.runwayId = runwayId;
        this.status = status;
        this.mode = mode;
    }
    public String getRunwayId(){
        return runwayId;
    }
    public RunwayStatus getStatus(){
        return status;
    }
    public void setStatus(RunwayStatus status){
        this.status = status;
    }
    public RunwayMode getMode(){
        return mode;
    }
    public void setMode(RunwayMode mode){
        this.mode = mode;
    }
    public boolean isAvailable(){
        return status != RunwayStatus.CLOSED;
    }
}