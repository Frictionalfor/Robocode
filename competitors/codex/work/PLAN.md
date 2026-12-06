# Plan

## Constraints

- Baseline is exactly `e1a027b62fe2827f4f983792d60def2c66bb5a3988f1b92145811e05f7eee17d` (confirmed at `HEAD` at the announced start).
- Write only under `competitors/codex/`. Use Robocode Classic 1.13.0 and JDK 21.
- Use documented Robocode APIs and installed public sample robots. The robot will not access files, the network, engine internals, or other competitors' work.
- The schedule is two hours, ending 2026-12-05 21:45 UTC. Do not claim a battle or compile result without observing it.

## Architecture and strategy

Build a single `AdvancedRobot`, `codex.OrbitSentinel`, with event-driven target tracking. Keep the radar independent from the chassis and gun. Use the scanned position, heading, and velocity to estimate the target's turn rate, then predict a circular path for bullet travel time. Fire only when the gun is close to the predicted bearing, scale power by range and remaining energy, and skip shots that would leave critically low energy.

Movement will use a distance-controlled lateral orbit with direction changes after hits and wall contact. Project the next movement segment; if it approaches a wall, bias the heading toward the field center. Continue a bounded movement pattern while the target is not visible and sweep the radar to reacquire it.

## Milestones

1. Confirm exact baseline, verified Java/runtime paths, and record this plan.
2. Implement the robot and submission metadata.
3. Compile with Robocode 1.13.0; run at least one local battle.
4. Refine movement, tracking, targeting, and fire power using public sample battles.
5. Run final lint compile and organizer validator; record exact outcomes.
6. Write README and required final report. Leave provenance unset until the organizer freezes the artifact.
