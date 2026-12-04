package com.atc.model;
import com.atc.model.FlightRequest.AircraftType;

public class SeparationMatrix{
    private double weatherMultiplier = 1.0; // spacing factor in badweather(1.2x or 1.5x idkyrkwtf=)))))

    public void setWeatherMultiplier(double multiplier){
        this.weatherMultiplier = multiplier;
    }

    // khoang thoi gian gian cach toi thieu btw chuyen truoc & chuyen sau
    public int getRequiredSeparation(FlightRequest prev, FlightRequest next){
        if(prev == null || next == null)
            return 0;
        int baseSeparation = 90; // mac dinh 90s nha bro

        //quy dinh khoang cach dua theo loai may bay(s)
        if(prev.getAircraftType() == AircraftType.HEAVY){
            if(next.getAircraftType() == AircraftType.LIGHT){
                baseSeparation = 180; // HEAVY truoc LIGHT need more space do turbulence
            }else if (next.getAircraftType() == AircraftType.MEDIUM){
                baseSeparation=120;
            }else{
                baseSeparation=90;
            }
        }else if (prev.getAircraftType() == AircraftType.MEDIUM){
            if(next.getAircraftType() == AircraftType.LIGHT){
                baseSeparation=120;
            }else{
                baseSeparation=90;
            }
        }else{ // LIGHT truoc
            baseSeparation=60;
        }
        //neu both flight cung cat hoac cung ha thi keep the same, and reverse
        return(int)Math.ceil(baseSeparation*weatherMultiplier);
    }
}