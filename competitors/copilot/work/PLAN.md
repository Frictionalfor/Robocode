# Plan

## Architecture

Create one `CopilotPulse` AdvancedRobot in the default Java package. Use public Robocode events and actions only; add no threads, file access, network access, reflection, process control, or undocumented APIs.

## Strategy

1. Configure independent radar and gun adjustment.
2. Keep a radar lock on each scan and widen the search after lost scans.
3. Predict linear enemy movement over bullet travel time and aim at the predicted position.
4. Fire distance-dependent powers from 0.8 to 2.8, capped by remaining energy.
5. Strafe perpendicular to the enemy, periodically reverse, and turn toward the field center near walls.
6. Reverse or back away after hits and wall collisions.
7. Compile, statically validate, and run local sample battles.

## Conservative choices

The robot uses the 800 x 600 configured battlefield dimensions and simple public-position clamping for prediction. It conservatively avoids firing below 0.60 energy.
