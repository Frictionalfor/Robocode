# Test log

Development began at 2026-12-05 19:45 UTC from exact baseline `e1a027b62fe2827f4f983792d60def2c66bb5a3988f1b92145811e05f7eee17d`.

## Environment

- `java -version`: OpenJDK 21.0.13.1.
- `javac -version`: 21.0.13.1.
- `sha256sum /home/frictional/robocode-1.13.0-setup.jar`: `8c5ab5d808c4b71a07f6a9f9a708bf8ea79e43b4f11e3470590b6d6bb5826e01`, matching config.
- Public samples came from the installed Robocode 1.13.0 `robots/sample` directory. The test home, helper, and build outputs stayed under this workspace's `work/` directory.

## Compile commands

```sh
javac -Xlint:all -cp '/home/frictional/robocode-1.13.0/libs/*' -d competitors/codex/work/build/robots competitors/codex/submission/src/codex/OrbitSentinel.java
javac -Xlint:all -cp '/home/frictional/robocode-1.13.0/libs/*' -d competitors/codex/work/build/runner competitors/codex/work/LocalBattle.java
```

Both completed with exit 0 and no compiler output or lint warnings. The robot was recompiled after the final targeting adjustment.

## Battle command and results

Local battles used the following command format (arguments shown separately below):

```sh
java -Djava.awt.headless=true -Duser.home=/home/frictional/RoboCodeBattle/competitors/codex/work/user-home -cp '/home/frictional/robocode-1.13.0/libs/*:competitors/codex/work/build/runner' LocalBattle /home/frictional/RoboCodeBattle/competitors/codex/work/test-home <class1> <class2> 25
```

The runner uses an 800×600 battlefield. Every listed test printed `BATTLE COMPLETED`; no battle errors were observed. The two class orders are local side-order variations, not the official tournament runner.

| Class arguments | OrbitSentinel (rank, score, wins) | Sample (rank, score, wins) |
|---|---|---|
| `codex.OrbitSentinel sample.SittingDuck` | 1, 4500, 25 | 2, 0, 0 |
| `sample.SittingDuck codex.OrbitSentinel` | 1, 4500, 25 | 2, 0, 0 |
| `codex.OrbitSentinel sample.SpinBot` | 1, 4459, 25 | 2, 528, 0 |
| `sample.SpinBot codex.OrbitSentinel` | 1, 4458, 25 | 2, 516, 0 |
| `codex.OrbitSentinel sample.TrackFire` | 1, 4201, 25 | 2, 531, 0 |
| `sample.TrackFire codex.OrbitSentinel` | 1, 4248, 25 | 2, 665, 0 |
| `codex.OrbitSentinel sample.RamFire` | 1, 4726, 25 | 2, 577, 0 |
| `sample.RamFire codex.OrbitSentinel` | 1, 4713, 25 | 2, 662, 0 |
| `codex.OrbitSentinel sample.Walls` | 1, 4556, 25 | 2, 906, 0 |
| `sample.Walls codex.OrbitSentinel` | 1, 4640, 25 | 2, 1006, 0 |
| `codex.OrbitSentinel sample.Tracker` | 1, 4588, 25 | 2, 454, 0 |
| `sample.Tracker codex.OrbitSentinel` | 1, 4612, 25 | 2, 466, 0 |
| `codex.OrbitSentinel sample.VelociRobot` | 1, 4300, 25 | 2, 306, 0 |
| `sample.VelociRobot codex.OrbitSentinel` | 1, 4267, 25 | 2, 238, 0 |
| `codex.OrbitSentinel sample.Crazy` | 1, 4075, 25 | 2, 229, 0 |
| `sample.Crazy codex.OrbitSentinel` | 1, 4122, 25 | 2, 216, 0 |
| `codex.OrbitSentinel sample.Corners` | 1, 4490, 25 | 2, 410, 0 |
| `sample.Corners codex.OrbitSentinel` | 1, 4173, 23 | 2, 380, 2 |
| `codex.OrbitSentinel sample.Target` | 1, 4007, 22 | 2, 180, 3 |
| `sample.Target codex.OrbitSentinel` | 1, 4236, 23 | 2, 124, 2 |
| `codex.OrbitSentinel sample.Fire` | 1, 4500, 24 | 2, 304, 1 |
| `sample.Fire codex.OrbitSentinel` | 1, 4556, 25 | 2, 224, 0 |
| `codex.OrbitSentinel sample.MyFirstRobot` | 1, 4572, 25 | 2, 408, 0 |
| `sample.MyFirstRobot codex.OrbitSentinel` | 1, 4571, 25 | 2, 396, 0 |
| `codex.OrbitSentinel sample.MyFirstJuniorRobot` | 1, 4235, 25 | 2, 402, 0 |
| `sample.MyFirstJuniorRobot codex.OrbitSentinel` | 1, 4271, 25 | 2, 378, 0 |
| `codex.OrbitSentinel sample.PaintingRobot` | 1, 4604, 25 | 2, 459, 0 |
| `sample.PaintingRobot codex.OrbitSentinel` | 1, 4593, 25 | 2, 441, 0 |

The initial two 25-round `sample.Target` tests, before the final targeting adjustment, were 18 and 19 OrbitSentinel wins. After reading the public sample's stationary-then-moving behavior, I cleared the turn-rate estimate when scans report near-zero velocity. The final-source tests above then reached 22 and 23 wins. Other pre-adjustment test outputs are omitted from this final matrix.

## Submission validation

Command:

```sh
python3 arena/validator/validate_submission.py competitors/codex/submission --json
```

Final observed result: `status=pass`, zero blocking findings, zero review findings, 9,580 bytes.

## Not tested

- Any other participant's robot or the official tournament runner.
- Official tournament scoring or fixed-seed replay. No battle seed is configured.
- CPU or memory ceilings. Config leaves resource limits unset.
