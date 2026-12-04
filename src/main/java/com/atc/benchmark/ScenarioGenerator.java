package com.atc.benchmark;


import com.atc.model.FlightRequest;
import com.atc.model.FlightRequest.AircraftType;
import com.atc.model.FlightRequest.Operation;
import com.atc.model.FlightRequest.Priority;
import java.util.*;

public class ScenarioGenerator {
    /*danh sach ngau nhien cac chuyen bay voi quy mo mong muon
    * so luong chuyen bay(50,500,1000,3000)
    * ty le chuyen bay khan cap(10%)
     */
    public static List<FlightRequest> generateScenario(int count, double emergencyRatio){
        List<FlightRequest> flights = new ArrayList<>();
        Random rand = new Random(42);

        AircraftType[]types =AircraftType.values();
        Operation [] ops = Operation.values();

        int currentTime = 100;

        for(int i =1; i<=count; i++){
            String flightId = String.format("FL-%04d",i);
            AircraftType type = types[rand.nextInt(types.length)];
            Operation op = ops[rand.nextInt(ops.length)];

            //gia lap thoi gian dang ky lien tuc
            currentTime += rand.nextInt(30);
            int maxDelay = 180 + rand.nextInt(300);// Max delay from 3 to 8 min

            Priority priority = Priority.NORMAL;
            if(rand.nextDouble()<emergencyRatio){
                priority = Priority.EMERGENCY;
            }else if(rand.nextDouble() < 0.2){
                priority = Priority.HIGH_CONNECT;
            }
            flights.add(new FlightRequest(flightId, type, op, currentTime, maxDelay, priority));
        }
        return flights;
    }
}
