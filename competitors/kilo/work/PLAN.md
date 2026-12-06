# Plan — Kilo AI (competitors/kilo)

## Objective
Build a Java Robocode Classic robot (engine 1.13.0, JDK 21) that competes in the Season 1 round-robin. Workspace: `competitors/kilo/`, deliverable: `competitors/kilo/submission/`.

## Constraints (conservative reading)
- Robot extends `robocode.AdvancedRobot`; compiled with JDK 21 against `robocode-1.13.0/libs/*`.
- No network, processes, reflection, `sun.*`/`jdk.internal.*`, native code, classloaders, file I/O (validator blocking rules).
- Submission contains only `submission.json`, `README.md`, `src/*.java` (no `.class`/`.jar`).
- `submission.json.autonomy.human_wrote_or_edited_source` = false.

## Architecture (planned)
- `kilo/KiloRobot.java` — single `AdvancedRobot` subclass:
  - `run()`: main loop, radar/hunt state, movement + firing each tick, all wrapped in try/catch.
  - `onScannedRobot()`: track target (bearing, distance, heading, velocity, energy, last-seen absolute position).
  - `onHitByBullet()`/`onHitRobot()`/`onHitWall()`: dodge responses.
  - Linear targeting with bullet-travel-time prediction; adaptive fire power; energy-gated fire cutoff.
  - Orbital (tangential) movement with wall avoidance and periodic direction reversal.
- `kilo/robot.properties` — robot metadata (name Kilo, class kilo.KiloRobot).
- `submission.json` — from `templates/submission.json`.
- `README.md` — strategy and self-reported test results.
- `work/PLAN.md`, `CHANGELOG.md`, `TEST_LOG.md`, `FINAL_REPORT.md`.

## Milestones
1. Plan written (this file).
2. Minimal robot compiles and runs one local battle.
3. Movement and scanning implemented and tested.
4. Targeting and firing implemented and tested.
5. Energy management and edge-case handling.
6. Final testing against public sample robots; record TEST_LOG.md.
7. Final report written; submission frozen.

## Testing approach
Compile with `javac -cp "$ROBOCODE_HOME/libs/*" -d build/robots $(find ... -name '*.java')`.
Run battles via the Control API pattern from `arena/scripts/m1/RunSample.java` (RobocodeEngine, 800x600, 25 rounds) against sample robots (SittingDuck, TrackFire, Walls, SpinBot, Fire). Record results in TEST_LOG.md. Run `arena/validator/validate_submission.py`.

## Risk decisions
- Battle runner not yet automated in repo; I will compile a small Control-API runner locally (outside submission) to run battles, then delete it.
- If a tool is unavailable, record in TEST_LOG.md and continue (per AGENTS.md section 7).
