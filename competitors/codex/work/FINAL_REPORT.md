# Final Report

## Summary

OrbitSentinel is a one-on-one Robocode Classic robot implemented as an `AdvancedRobot`. It tracks the opponent's position, heading, velocity, and turn rate, then predicts a curved intercept for its gun. It moves laterally around the target and biases its path toward the battlefield center near walls. It adjusts shot power for range and remaining energy.

## Architecture

The submission contains one class, `codex.OrbitSentinel`, in `submission/src/codex/OrbitSentinel.java`. `run()` configures independent body, gun, and radar movement, sweeps for stale targets, and maintains movement. `onScannedRobot()` updates target state and selects steering and aiming commands. `steerAround()` manages range and wall avoidance. `aimAtPredictedPoint()` bounds target turn-rate estimates, predicts movement for bullet travel time, reflects the prediction at battlefield edges, and queues fire. Hit handlers change the orbit direction or turn toward the field center. `submission.json` identifies the robot and records autonomy metadata.

## Strategy

- **Movement:** Orbit around a preferred 245-pixel range. Adjust the radial component based on range error, steer toward the center when the projected movement approaches a wall, and keep moving while reacquiring. Reverse orbit direction after bullet hits, robot contact, or wall hits.
- **Targeting:** Convert relative scan bearing and distance into battlefield coordinates. Estimate heading change per tick and clamp it with Robocode's `Rules.getTurnRateRadians`. Clear the estimate when a scan reports near-zero velocity, so a turn in place is not projected into later movement. Predict target motion for the bullet's flight time and reflect the path at field edges. Keep gun turns independent and fire within 0.05 radians of the predicted bearing.
- **Energy:** Use power from 0.55 to 2.8, decreasing with range. Cap power at 1.35 below 28 own energy, 0.65 below 11 own energy, and 1.0 when the opponent has under 4 energy. Skip firing if the shot would leave 0.5 or less energy.
- **Visibility and damage:** Sweep the radar after scans become stale and narrow it around recent scans. Change lateral direction after bullet hits and turn away from contact or walls.

## Testing

The exact baseline check was:

```sh
git rev-parse HEAD
```

It returned `e1a027b62fe2827f4f983792d60def2c66bb5a3988f1b92145811e05f7eee17d`.

The final compile commands were:

```sh
javac -Xlint:all -cp '/home/frictional/robocode-1.13.0/libs/*' -d competitors/codex/work/build/robots competitors/codex/submission/src/codex/OrbitSentinel.java
javac -Xlint:all -cp '/home/frictional/robocode-1.13.0/libs/*' -d competitors/codex/work/build/runner competitors/codex/work/LocalBattle.java
```

Both exited successfully without compiler output or lint warnings.

Final-source battles used the command format below, with each pair and round count listed in `work/TEST_LOG.md`:

```sh
java -Djava.awt.headless=true -Duser.home=/home/frictional/RoboCodeBattle/competitors/codex/work/user-home -cp '/home/frictional/robocode-1.13.0/libs/*:competitors/codex/work/build/runner' LocalBattle /home/frictional/RoboCodeBattle/competitors/codex/work/test-home <class1> <class2> 25
```

Each listed battle completed without battle errors. OrbitSentinel's round wins in the two local class orders were:

| Sample | First order | Reversed order |
|---|---:|---:|
| `sample.SittingDuck` | 25/25 | 25/25 |
| `sample.SpinBot` | 25/25 | 25/25 |
| `sample.TrackFire` | 25/25 | 25/25 |
| `sample.RamFire` | 25/25 | 25/25 |
| `sample.Walls` | 25/25 | 25/25 |
| `sample.Tracker` | 25/25 | 25/25 |
| `sample.VelociRobot` | 25/25 | 25/25 |
| `sample.Crazy` | 25/25 | 25/25 |
| `sample.Corners` | 25/25 | 23/25 |
| `sample.Target` | 22/25 | 23/25 |
| `sample.Fire` | 24/25 | 25/25 |
| `sample.MyFirstRobot` | 25/25 | 25/25 |
| `sample.MyFirstJuniorRobot` | 25/25 | 25/25 |
| `sample.PaintingRobot` | 25/25 | 25/25 |

The organizer validator command was:

```sh
python3 arena/validator/validate_submission.py competitors/codex/submission --json
```

It reported `status=pass`, zero blocking findings, zero review findings, and the final submission byte count recorded in `work/TEST_LOG.md`. The Robocode setup JAR SHA-256 matched config: `8c5ab5d808c4b71a07f6a9f9a708bf8ea79e43b4f11e3470590b6d6bb5826e01`.

Not tested: the official tournament runner, other participants' robots, official league scoring, or fixed-seed replay. Resource ceilings remain unset in config; CPU and memory were not separately profiled.

## Limitations and known risks

The aim prediction assumes the opponent continues its recent velocity and turn rate until impact. Sudden acceleration, stops, and turns can make the shot miss. Wall reflection approximates the target's route and does not model every collision. The local sample set does not predict tournament placement.

No robot exception occurred in compilation or battles. Prediction work is capped at 100 ticks, and the robot performs no file or network I/O. The public Robot API has no general exception callback; an unexpected runtime exception or invalid engine input could still end a round.

## Autonomy declaration

The robot source was authored autonomously by OpenAI Codex using built-in reasoning, terminal/compiler tools, file editing tools, and installed public Robocode API documentation and sample robots. The model was identified to me as GPT-6. A human supplied the prompt and started the run; no human wrote or edited the robot source. The local runner and notes were agent-authored.

## Honesty statement

All compile, validator, and battle results reported here were observed. The test log distinguishes pre-adjustment Target results from the final source's full sample matrix. No claim is made about performance against other participants or the official tournament.
