# Real-Time Runway Sequencing and Conflict Resolution

Final project for **Data Structures and Algorithms**.
Huỳnh Ngọc Trúc Phương (ITDSIU25031) · Đặng Hoàng Quân (ITDSIU25035)

A Java Swing simulator that assigns landings and take-offs to two runways and re-plans the schedule when an emergency is injected, a runway is closed or reopened, or the weather changes. Two schedulers share one interface:

- **Baseline (FIFO)**: serves flights in queue order and ignores priority.
- **Dynamic**: takes flights from a `PriorityQueue` (EMERGENCY > HIGH_CONNECT > NORMAL, then earlier target) and keeps one `TreeMap` (red-black tree) of start times per runway. `floorEntry` / `ceilingEntry` find the flights just before and after a candidate time, so the earliest safe slot is found with O(log n) lookups.

`ScheduleValidator` checks every schedule independently for separation and maximum-delay violations.

## Requirements

- JDK 9 or later (the code uses `List.of`); developed with **Java 21**.
- No external libraries for the program. JUnit is only needed for the tests and is included in `lib/`.
- Optional: Visual Studio Code with the *Extension Pack for Java*.

## How to run the program (GUI)

The entry point is **`src/main/java/com/atc/gui/MainFrame.java`**.

### In Visual Studio Code

1. Open the project folder (the folder that contains `src/` and `lib/`).
2. Open `src/main/java/com/atc/gui/MainFrame.java`.
3. Click **Run** above the method:

   ```java
   public static void main(String[] args) {
   ```

4. The window opens with the header *“SYSTEM COORDINATED STREAMING / WING LANDING & REAL-TIME CONFLICT SOLVING SYSTEM”* opens.

If VS Code reports wrong package names, right-click `src/main/java` and choose **Add Folder to Java Source Path**, then run again.

### From the command line

Run from the project folder:

```bash
# compile
javac -d bin $(find src/main -name "*.java")

# start the GUI
java -cp bin com.atc.gui.MainFrame
```

On Windows PowerShell, compile with:

```powershell
javac -d bin (Get-ChildItem -Recurse src/main -Filter *.java).FullName
java -cp bin com.atc.gui.MainFrame
```

## Using the GUI

| Control | What it does |
|---|---|
| **1. Loadings (50 flights)** | Loads the fixed scenario `generateScenario(50, 0.0)`: 50 seeded flights, no emergencies |
| **2. Run Baseline (FIFO)** | Schedules every flight that has not landed with the Baseline and restarts the animation |
| **3. Run Dynamic DSA** | Same with the Dynamic scheduler |
| **Inject Emergency** | Adds a HEAVY emergency landing and re-plans with Dynamic; landed and moving aircraft stay fixed |
| **Close / Open Runway 1** | Toggles RWY-01 and re-plans |
| **Bad Weather 1.5x / Normal Weather 1.0x** | Multiplies every separation by 1.5 (rounded up) or back to 1.0, then re-plans |
| **Reset System** | Reloads the initial state |
| **[Pause] / [Play]**, **Speed: Slow / Normal / Fast** | Stops or resumes the clock; 0.04, 0.1 or 0.2 simulated seconds per 40 ms tick |
| **FIFO: Real-Time / Step-by-Step** | Shows all aircraft at their real times, or one at a time in queue order |

The window has three areas: the runway lanes (green NORMAL, amber HIGH_CONNECT, red EMERGENCY; a closed runway is hatched), the FIFO queue (`[OK]` finished, `[X]` rejected), and **Live Evidence** (validator status, total and maximum delay, running time, heap in use, and a log).

Suggested demo: **Loadings → Run Baseline → Run Dynamic → Inject Emergency → Close Runway 1 → Bad Weather 1.5x**.
Right after Loadings, Run Baseline shows `SCHEDULED 19` (total delay 5,252 s) and Run Dynamic shows `SCHEDULED 21` (3,075 s).

## Benchmark (no GUI)

```bash
java -cp bin com.atc.benchmark.BenchmarkRunner
```

Runs both schedulers on 50, 500, 1,000 and 3,000 generated flights (`generateScenario(n, 0.05)`, fixed seed 42, two runways) and prints running time, heap difference, total delay and the validator result. Total delays are the same on every run; times are single cold runs and vary between runs.

## Tests

```bash
javac -d bin -cp bin:lib/junit-platform-console-standalone-6.1.3.jar $(find src/test -name "*.java")
java -jar lib/junit-platform-console-standalone-6.1.3.jar execute -cp bin --scan-class-path
```

On Windows, use `;` instead of `:` in the class path.

- `ScheduleValidatorTest`: the Baseline schedules three flights on one runway without conflict.
- `DynamicSchedulerTest`: Dynamic places an emergency LIGHT at its target (105 s) ahead of a NORMAL HEAVY.

## Project structure

```
src/main/java/com/atc/
  model/      FlightRequest, Runway, SeparationMatrix, ScheduledSlot, SimulationEvent
  core/       RunwayScheduler, BaselineGreedyScheduler, DynamicConflictScheduler
  verify/     ScheduleValidator
  benchmark/  ScenarioGenerator, BenchmarkRunner
  gui/        MainFrame (entry point), RunwayTimelinePanel, LiveEvidencePanel, ControlPanel
src/test/java/com/atc/
  ScheduleValidatorTest, DynamicSchedulerTest
lib/
  junit-platform-console-standalone-6.1.3.jar
```

## Model

Separation (seconds, start to start; multiplied by 1.5 and rounded up in bad weather):

| Leader \ Follower | LIGHT | MEDIUM | HEAVY |
|---|---|---|---|
| HEAVY | 180 | 120 | 90 |
| MEDIUM | 120 | 90 | 90 |
| LIGHT | 60 | 60 | 60 |

The table satisfies the triangle inequality, so the schedulers and the validator only need to check neighbouring flights on a runway. Runway occupancy is 23 / 30 / 45 s for LIGHT / MEDIUM / HEAVY.

## Complexity

| Component | Time | Extra space |
|---|---|---|
| Baseline | O(n·R) | O(n + R) |
| Dynamic | O(n log n + n·R·(k+1)·log n); worst case O(n²·R·log n) | O(n) |
| Validator | O(n log n) | O(n) |

n = flights, R = open runways, k = conflicts per slot search.

## Known limitations

- The GUI always loads one fixed 50-flight scenario; larger inputs run only in `BenchmarkRunner`.
- Switching to bad weather mid-run can show CONFLICT, because flights that already landed are re-checked with the new factor.
- Pressing Run Baseline after some flights have completed can show CONFLICT, because the Baseline does not receive fixed flights.
- Both schedulers are greedy and not optimal. The Baseline's system-wide FIFO gap makes it weaker than a parallel FCFS.
- `BenchmarkRunner` prints no rejection counts and times single cold runs.
- `RunwayMode`, `ScheduledSlot`, `SimulationEvent` and the statuses `DELAYED` and `CANCELLED` are declared but not used.
