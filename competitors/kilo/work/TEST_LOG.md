# Test Log — Kilo AI

Environment: OpenJDK 21.0.13.1, Robocode Classic 1.13.0 at /home/frictional/robocode-1.13.0.
Battlefield: 800 x 600, 25 rounds per battle, headless Control API runner (RunBattle.java, kept in /tmp/kilo, NOT part of submission).

## Build

Command:
  export ROBOCODE_HOME=/home/frictional/robocode-1.13.0
  javac -cp "$ROBOCODE_HOME/libs/*" -d /tmp/kilo/build \
    /home/frictional/RoboCodeBattle/competitors/kilo/submission/src/kilo/KiloRobot.java

Result: EXIT=0, no warnings.

## Battles (Control API, 25 rounds, headless)

Runner usage: java -Djava.awt.headless=true -cp "$ROBOCODE_HOME/libs/*:." RunBattle <home> <robotSpecs> <rounds> <prefix>

| Opponent | Kilo result (firsts/25) | Kilo score | Opponent score | Errors | Outcome |
|----------|------------------------|------------|----------------|--------|---------|
| sample.SittingDuck | 25 | 4571 | 0 | 0 | Kilo win |
| sample.TrackFire | 22 | 4004 | 1334 | 0 | Kilo win |
| sample.Walls | 22 | 3989 | 852 | 0 | Kilo win |
| sample.SpinBot | 19 | 3643 | 1124 | 0 | Kilo win |
| sample.Fire | 22 | 4233 | 511 | 0 | Kilo win |
| sample.Crazy | 19 | 3089 | 649 | 0 | Kilo win |
| sample.RamFire | 22 | 4440 | 888 | 0 | Kilo win |
| sample.Target | 25 | 4528 | 13 | 0 | Kilo win |
| sample.VelociRobot | 17 | 3077 | 1203 | 0 | Kilo win |
| sample.MyFirstRobot | 19 | 3781 | 760 | 0 | Kilo win |
| sample.Corners | 7 | 1798 | 1557 | 0 | Kilo win |

All 11 sample-robot matchups: Kilo won every battle (rank 1 in every orientation), 0 battle errors, no unhandled exceptions.

Note: opponent scores omitted above for brevity; full per-round output was observed in the terminal. All battles reported "BATTLE COMPLETED" with exit code 0.

## Not tested
- Tournament round-robin against the other three Season 1 competitors (not available; their submissions are not readable per fairness rules).
- The organizer's automated battle runner / schedule (arena/controller/schedule.py generates specs; battle execution is planned M2, not yet available).
- Robocode GUI / interactive mode (headless only).
- Resource limits (cpu_cores, memory_mb, battle_timeout_seconds are PLANNED/null in config/season-01.json; not yet enforced).
