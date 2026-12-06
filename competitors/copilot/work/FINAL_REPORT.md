# Final Report

## Summary

CopilotPulse is an AdvancedRobot for the Season 1 800 x 600 battlefield. It locks radar onto the enemy, predicts linear movement for its gun, and varies fire power by range and energy. It strafes perpendicular to the target, reverses after hits, and moves inward near walls.

The implementation uses only public Robocode APIs and contains no network, process, reflection, native, or file-access behavior.

## Architecture

- `submission/src/CopilotPulse.java`: main robot, movement, targeting, firing, and recovery logic.
- `submission/CopilotPulse.properties`: Robocode name and class metadata.
- `submission/submission.json`: participant, engine, JDK, and autonomy metadata.
- `submission/README.md`: public strategy summary.
- `work/`: plan, changelog, test log, and this report.

## Strategy

The robot keeps independent radar and gun adjustment, widens its scan after losing radar contact, and uses linear enemy-position prediction. Fire power ranges from 0.8 to 2.8, is capped by remaining energy, and is disabled below 0.60 energy.

Movement is perpendicular strafing with periodic reversals, a 125-pixel edge margin, and inward movement at walls. A hit reverses direction and backing away reduces repeated exposure.

## Testing

Compilation with JDK 21 succeeded against Robocode 1.13.0. Static validation passed with 0 blocking findings and 0 review findings.

Observed isolated 10-round battles:
- SittingDuck: won 10-0
- Corners: won 9-1
- RamFire: won 10-0
- Walls: won 10-0

The full participant round robin was not tested.

## Limitations and known risks

Linear prediction assumes constant enemy heading and velocity. It does not learn a movement pattern. Wall behavior is clamped in the target estimator, and strafing is deliberately simple. Local sample performance does not prove tournament performance.

Callback-level runtime guards isolate rejected engine actions, but no future engine exception path can be fully eliminated or promised.

## Autonomy declaration

Tools used: GitHub Copilot CLI, Bash, Java 21 compiler, Robocode 1.13.0, and local file editing. The model is recorded as `Auto` because no underlying model name was exposed. No human wrote or edited the robot code.

## Honesty statement

All battle outcomes in this report were observed locally. No outcome was invented. The participant round robin and 25-round-per-orientation matches are explicitly untested.
