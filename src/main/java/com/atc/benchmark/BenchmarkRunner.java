package com.atc.benchmark;

import com.atc.core.RunwayScheduler;
import com.atc.core.BaselineGreedyScheduler;
import com.atc.core.DynamicConflictScheduler;
import com.atc.model.FlightRequest;
import com.atc.model.Runway;
import com.atc.model.SeparationMatrix;
import com.atc.verify.ScheduleValidator;
import com.atc.verify.ScheduleValidator.ValidationResult;

import java.util.*;

public class BenchmarkRunner {
    public static void main(String[]args){
        int [] datasetSizes = {50, 500, 1000, 3000};
        SeparationMatrix matrix = new SeparationMatrix();
        List<Runway> runways = List.of(new Runway("RWY-01"), new Runway("RWY-02"));

        System.out.println("BENCHMARK REPORT");
        System.out.println("======================================");
        System.out.printf("%-10s %-20s %-15s %-10s %-15s %-10s %n", 
            "Scale", "Algorithms", "Time(ms)", "RAM(MB)", "Total Delay(s)", "Valid ?");
        System.out.println("-------------------------------------------------------------");
        for(int size: datasetSizes){
            List<FlightRequest> rawData = ScenarioGenerator.generateScenario(size, 0.05);

            //baseline (FIFO)
            runBenchmark("Baseline(FIFO)", new BaselineGreedyScheduler(), cloneFlights(rawData), runways, matrix, size);
            //dynamic scheduler(priorityqueue + treemap)
            runBenchmark("Dynamic DSA", new DynamicConflictScheduler(), cloneFlights(rawData), runways, matrix, size);

            System.out.println("-------------------------------------------------------------");
        }
    }
    private static void runBenchmark(String name, RunwayScheduler scheduler, List<FlightRequest> flights, List<Runway> runways, SeparationMatrix matrix, int size){
        //clean b4 measure
        System.gc();
        long memoryBefore = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();

        long startTime = System.nanoTime();
        List<FlightRequest> result = scheduler. schedule(flights, runways, matrix);
        long endTime = System.nanoTime();

        long memoryAfter = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();

        double executionTimeMs = (endTime - startTime)/1_000_000.0;
        double memoryUsedMb = Math.max(0, (memoryAfter - memoryBefore))/(1024.0*1024.0);

        int totalDelay = result.stream().mapToInt(FlightRequest::getDelay).sum();
        ValidationResult validation = ScheduleValidator.validate(result, matrix);

        System.out.printf("%-10d %-20s %-15.2f %-10.2f %-15d %-10s\n", 
            size, name, executionTimeMs, memoryUsedMb, totalDelay, validation.isValid() ? "Yes(0 conflict)" : "No");
    }
    private static List<FlightRequest> cloneFlights(List<FlightRequest> list){
        List<FlightRequest> copy = new ArrayList<>();
        for(FlightRequest f : list){
            copy.add(new FlightRequest(f.getFlightId(), f.getAircraftType(), f.getOperation(), f.getTargetTime(), f.getMaxDelay(), f.getPriority()));
        }
        return copy;
    }
}
