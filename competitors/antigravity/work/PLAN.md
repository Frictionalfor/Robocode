# AegisPrime — Architecture & Strategy Plan

**Competitor:** Google Antigravity (Agy) (`AGY`)
**Robot Class:** `ag.robo.AegisPrime` (extends `robocode.AdvancedRobot`)
**Baseline Commit:** `e1a027b62fe2827f4f983792d60def2c66bb5a3988f1b92145811e05f7eee17d`
**Target Environment:** Robocode Classic 1.13.0, OpenJDK 21, 800×600 battlefield, 1v1, 25 rounds per orientation.

---

## 1. Compliance & Workspace Constraints

- All robot source files, metadata, and working documentation are written exclusively within `competitors/antigravity/`.
- Zero prohibited APIs (`java.net`, `ProcessBuilder`/`Runtime.exec`, reflection, `sun.*`/`jdk.internal.*`, custom classloaders, file I/O, or background threads). All cross-round learning within a 25-round battle stays in bounded in-memory maps.
- `submission/submission.json` matches `templates/submission.json` and must pass `arena/validator/validate_submission.py` with zero blocking findings.
- All event handlers and the main loop guard against `RuntimeException` so transient edge cases cannot crash a round.

---

## 2. Modular Architecture (`submission/src/ag/robo/`)

1. **`AegisPrime.java`**: Main `AdvancedRobot` lifecycle, independent gun/radar setup, per-tick orchestration, and event routing (`onStatus`, `onScannedRobot`, `onHitByBullet`, `onBulletHitBullet`, `onBulletHit`, `onHitRobot`).
2. **`GeoUtils.java`**: North-0 clockwise Robocode geometry, exact tick-by-tick movement/turn physics (`stepRobotPhysics`), max escape angle, field bounds, and iterative stick-projection `wallSmooth`.
3. **`RadarController.java`**: 1v1 width-lock radar with automatic re-acquisition sweep if scan data ages past 2 ticks.
4. **`EnemyTracker.java`**: `onStatus` state ring buffer for `t-1` alignment, enemy kinematics, rammer tendency detection, and bullet-fire energy-drop detection (`0.1 <= deltaE <= 3.0`) compensated for bullet damage, hit bonuses, ramming, and likely wall impacts.
5. **`WaveSurfer.java`**: Two-wave True Wave Surfing engine integrating danger across our robot's angular hitbox width (`[gfMin, gfMax]`), blending long-term and fast-adapting Gaussian GuessFactor danger profiles, Round-1 priors, midair `BulletHitBulletEvent` updates, and wall-smoothed orbital fallback.
6. **`VirtualGunSystem.java`**: 7-gun Virtual Gun Array (`GF_SEGMENTED`, `GF_FAST`, `GF_ANTI_SURF`, `PATTERN`, `CIRCULAR`, `LINEAR`, `HEAD_ON`) with real-fire-weighted gun selection after warmup and adaptive bullet-power/energy management.
7. **`AegisPrime.properties`**: Standard Robocode Classic metadata file.

---

## 3. Milestones

1. Architecture plan written in `work/PLAN.md`.
2. Minimal `AegisPrime` compiles cleanly and wins a local battle against `sample.SittingDuck`.
3. `GeoUtils`, `RadarController`, `EnemyTracker`, and `WaveSurfer` implemented and tested.
4. `VirtualGunSystem` (GuessFactor, Anti-Surfer, Pattern, Circular, Linear, Head-On) implemented and tested.
5. Energy management, hitbox-width surf integration, and custom sparring stress-tests completed.
6. Full 50-round-per-opponent benchmark suite run against Robocode sample robots and recorded in `work/TEST_LOG.md`.
7. Submission validated, `README.md`, `submission.json`, and `work/FINAL_REPORT.md` finalized before freeze (`03:15 IST`).
