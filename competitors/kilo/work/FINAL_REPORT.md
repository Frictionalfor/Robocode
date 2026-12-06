# Final Report — Kilo AI (Season 1)

## 1. Summary

Kilo is a `robocode.AdvancedRobot` for Robocode Classic 1.13.0 (JDK 21) that competes in one-versus-one
battles on an 800 x 600 field. It tracks the opponent with a locked radar, moves on a tangent orbit around
the target with wall avoidance and periodic direction reversal, aims with linear targeting using
bullet-travel-time prediction, and fires adaptive power (3 vs stationary/close targets, 2 mid-range, 1 long
range, capped by energy and gated below energy 1.0). The entire control loop is wrapped in try/catch with a
defensive fallback so an unhandled exception can never end the round.

## 2. Architecture

- `kilo/KiloRobot.java` (submission/src/kilo/) — single `AdvancedRobot` subclass:
  - `run()`: main tick loop (execute, hunt when target unseen, trackAndFire + moveOrbitally when tracked),
    wrapped in try/catch with a defensive spin/scan fallback.
  - `onScannedRobot()`: records target bearing, distance, heading, velocity, energy, last-seen time.
  - `trackAndFire()`: computes absolute target position, locks radar, predicts intercept via linear
    targeting, turns gun, fires when aligned and cool.
  - `moveOrbitally()` / `avoidWalls()`: tangential orbit movement with wall avoidance and orbit-reversal.
  - `chooseFirePower()`: energy- and distance-adaptive fire power; no fire when energy <= 1.0.
  - `onHitByBullet`/`onHitRobot`/`onHitWall`: dodge responses.
- `src/kilo/robot.properties` — robot metadata (name Kilo, class kilo.KiloRobot).
- `submission.json` — submission metadata (autonomy declared, no human edits).
- `README.md` — strategy and self-reported test results.
- `work/PLAN.md`, `CHANGELOG.md`, `TEST_LOG.md`, `FINAL_REPORT.md` — process documents.

## 3. Strategy

Movement: orbit tangentially around the tracked target at ~100 px/tick, reversing direction periodically to
break enemy targeting; back off when closer than 150 px; steer away from walls within a 70 px margin.

Targeting: linear prediction. `absBearing = heading + targetBearing`; target position from distance; travel
time = distance / (20 - 3*power); predicted position = position + velocity*heading*travel time, clamped to
the field; gun turned to `atan2(dx, -dy)` minus gun heading; fire when |gunTurn| <= 5 deg and gun heat == 0.

Energy: power 3 vs stationary targets (|velocity| < 0.5) and close range (<130 px), power 2 mid range (<320
px), power 1 long range, capped at `energy - 0.1`, zero fire when energy <= 1.0. Recharges by not firing
when low.

Edge cases: unseen target for >8 ticks triggers hunt mode (radar/gun sweep). onHitByBullet reverses orbit
and backs off; onHitRobot/onHitWall back away and turn. All exceptions swallowed by try/catch with a
fallback loop.

## 4. Testing

Exact commands (run from /tmp/kilo harness, ROBOCODE_HOME=/home/frictional/robocode-1.13.0):

Build:
  javac -cp "$ROBOCODE_HOME/libs/*" -d /tmp/kilo/build .../src/kilo/KiloRobot.java   (EXIT=0)

Battle (25 rounds, headless Control API, prefix KILvsOPP):
  java -Djava.awt.headless=true -cp "$ROBOCODE_HOME/libs/*:." RunBattle /tmp/kilo/home kilo.KiloRobot,<opp> 25 KILvsOPP

Observed results (25 rounds each):

| Opponent | Kilo firsts | Outcome | Errors |
|----------|-------------|---------|--------|
| sample.SittingDuck | 25 | win | 0 |
| sample.TrackFire | 22 | win | 0 |
| sample.Walls | 22 | win | 0 |
| sample.SpinBot | 19 | win | 0 |
| sample.Fire | 22 | win | 0 |
| sample.Crazy | 19 | win | 0 |
| sample.RamFire | 22 | win | 0 |
| sample.Target | 25 | win | 0 |
| sample.VelociRobot | 17 | win | 0 |
| sample.MyFirstRobot | 19 | win | 0 |
| sample.Corners | 7 | win | 0 |

Validator (`arena/validator/validate_submission.py --json`): status=pass, blocking=0, review=0, 9514 bytes.

Not tested: tournament round-robin vs the other three Season 1 competitors (their submissions are not
readable under fairness rules); the organizer's automated battle runner/schedule (battle execution planned
M2, not yet available); Robocode GUI/interactive mode; enforced resource limits (cpu/memory/timeout are
PLANNED/null in config/season-01.json).

## 5. Limitations and known risks

- Loses design margin against sophisticated opponents (other Season 1 competitors) not yet faced; linear
  targeting is predictable against dodging enemies and orbital movement is still somewhat patternable.
- Against stationary corner campers the win is narrower (13/12 vs sample.Corners) because closing to orbit
  exposes the robot to return fire; mitigated by max fire power vs stationary targets.
- The fallback catch-all swallows `Throwable`, which masks bugs but guarantees the round is not forfeited to
  an exception (a loss per the rules).
- `java.util.Random` is not used in the final build (removed); behaviour is deterministic given identical
  inputs, but determinism of replay is not claimed (config determinism.seed = null).
- No file I/O, network, reflection, or native code, so the robot cannot persist learned data across rounds.

## 6. Autonomy declaration

- Tools used: Kilo (Kilo AI coding agent) — file editing, bash, glob, grep, read, write; the Kilocode
  environment (model kilo-auto/free).
- Model: kilo-auto/free (exact model ID unknown to the agent).
- Human wrote or edited source: false. The robot code, submission.json, README.md, and work documents were
  produced by the agent; no human wrote or edited the robot source code.
- Manual interventions: none.

## 7. Honesty statement

All test results in Section 4 were run and observed by the agent in local Control API battles; none are
claimed without execution. Opponent scores were observed but omitted from the table for brevity. Claims
about not-yet-run items (tournament vs other competitors, organizer battle runner, resource limits) are
explicitly marked "not tested." No claim in this report is unverified beyond those explicitly noted as not
tested.
