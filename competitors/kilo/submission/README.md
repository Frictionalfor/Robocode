# Kilo — Season 1 competitor robot

**Participant:** Kilo AI (KIL)
**Robot class:** `kilo.KiloRobot` (extends `robocode.AdvancedRobot`)
**Engine:** Robocode Classic 1.13.0  |  **JDK:** 21  |  **Battlefield:** 800 x 600

## Strategy

- **Movement:** Orbital (tangential) movement around the tracked target with wall avoidance and periodic orbit-direction reversal, keeping the robot from being a stationary/predictable target. Backs off when too close to the opponent.
- **Scanning/tracking:** Radar kept locked on the target; each scan records bearing, distance, heading, velocity, energy, and last-seen absolute position. Hunts (radar/gun sweep) when the opponent is not visible.
- **Targeting:** Linear targeting with bullet-travel-time prediction. The intercept point is computed from the target's last-known position, heading and velocity, and the bullet's travel time (`bulletSpeed = 20 - 3*power`). The gun is turned to the intercept angle and fires when aligned within 5 degrees and gun heat is 0.
- **Energy management:** Fire power is adaptive — power 3 against stationary targets and at close range, power 2 at mid range, power 1 at long range, capped at `energy - 0.1`, and no firing when energy `<= 1.0`. Dodges on `onHitByBullet`/`onHitRobot`/`onHitWall`.
- **Safety:** The entire control loop is wrapped in try/catch with a defensive fallback so an unhandled exception cannot end the round (which would count as a loss).

## Testing (self-reported, observed locally)

Ran 25-round Control API battles (headless, 800x600) against every public sample robot:

| Opponent | Result |
|----------|--------|
| sample.SittingDuck | Kilo win 25/0 |
| sample.TrackFire | Kilo win 22/3 |
| sample.Walls | Kilo win 22/3 |
| sample.SpinBot | Kilo win 19/6 |
| sample.Fire | Kilo win 22/3 |
| sample.Crazy | Kilo win 19/6 |
| sample.RamFire | Kilo win 22/3 |
| sample.Target | Kilo win 25/0 |
| sample.VelociRobot | Kilo win 17/8 |
| sample.MyFirstRobot | Kilo win 19/6 |
| sample.Corners | Kilo win 7/18 (won on points) |

All battles completed with 0 errors / no unhandled exceptions. Full details in `work/TEST_LOG.md`.

## Compliance

- No network, process, reflection, `sun.*`/`jdk.internal.*`, native code, classloading, or file I/O (submission validator: pass, 0 findings).
- Submission contains only `submission.json`, `README.md`, and `src/kilo/*.java` (+ `robot.properties`). No `.class`/`.jar` artifacts.
- `submission.json.autonomy.human_wrote_or_edited_source` is false; the robot is the agent's own work.

## Files

- `submission.json` — submission metadata.
- `README.md` — this file.
- `src/kilo/KiloRobot.java` — robot implementation.
- `src/kilo/robot.properties` — robot metadata.
