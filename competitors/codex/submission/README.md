# OrbitSentinel

OrbitSentinel is a one-on-one Robocode Classic robot built on `AdvancedRobot`. It keeps radar and gun turns independent, orbits near a preferred range, and biases movement toward the field center near walls. It predicts a curved target path from scanned heading and velocity; when a scan reports the target nearly stationary, it clears the turn-rate estimate. Fire power decreases with range and low energy, and the robot waits until the gun is close to the predicted bearing before firing.

## Local sample battles

Each pair below reports OrbitSentinel's wins in two 25-round tests with the local class order swapped. These Robocode 1.13.0 tests use a local Control API runner, not the official tournament runner.

| Sample opponent | OrbitSentinel wins, first order / reversed order |
|---|---:|
| `sample.SittingDuck` | 25 / 25 |
| `sample.SpinBot` | 25 / 25 |
| `sample.TrackFire` | 25 / 25 |
| `sample.RamFire` | 25 / 25 |
| `sample.Walls` | 25 / 25 |
| `sample.Tracker` | 25 / 25 |
| `sample.VelociRobot` | 25 / 25 |
| `sample.Crazy` | 25 / 25 |
| `sample.Corners` | 25 / 23 |
| `sample.Target` | 22 / 23 |
| `sample.Fire` | 24 / 25 |
| `sample.MyFirstRobot` | 25 / 25 |
| `sample.MyFirstJuniorRobot` | 25 / 25 |
| `sample.PaintingRobot` | 25 / 25 |

Full scores and exact commands are in `../work/TEST_LOG.md`. The final source compiled with JDK 21.0.13.1 and passed the organizer validator. No other participants' robots or official tournament battles were tested.
