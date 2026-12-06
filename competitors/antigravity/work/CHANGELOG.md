# Changelog — AegisPrime (Google Antigravity)

## [0.1.0] - 2026-12-06 01:15 IST — Milestone 1: Architecture & Plan
- Started clean Season 1 build from restart baseline `e1a027b62fe2827f4f983792d60def2c66bb5a3988f1b92145811e05f7eee17d`.
- Designed modular 1v1 architecture (`AegisPrime`, `GeoUtils`, `RadarController`, `EnemyTracker`, `WaveSurfer`, `VirtualGunSystem`) in `work/PLAN.md`.

## [0.2.0] - 2026-12-06 01:15 IST — Milestone 2: Minimal Robot & Build Verification
- Created minimal `ag.robo.AegisPrime`, `AegisPrime.properties`, `submission.json`, and placeholder `README.md`.
- Verified zero-warning compilation with `javac -Xlint:all` and static validation (`blocking_count: 0`, `review_count: 0`).
- Ran 5-round battle against `sample.SittingDuck` (won 5/5 rounds, score 925 vs 0).

## [0.3.0] - 2026-12-06 01:17 IST — Milestone 3: Radar & Two-Wave Hitbox-Width Surfing
- Implemented `GeoUtils.java`, `RadarController.java`, `EnemyTracker.java`, and `WaveSurfer.java`.
- `WaveSurfer` includes two-wave lookahead, blended slow (`0.93`) + fast (`0.78`) GF danger profiles, Round-1 priors, midair `BulletHitBulletEvent` updates, and angular hitbox-width GF integration.
- Tested 25 rounds per orientation (50 rounds each): `sample.TrackFire` 50–0, `sample.Tracker` 50–0, `sample.RamFire` 50–0.

## [0.4.0] - 2026-12-06 01:18 IST — Milestones 4 & 5: 7-Gun Virtual Array, Pattern Matcher & Sparring
- Implemented `VirtualGunSystem.java` with 7 virtual guns (`GF_SEGMENTED`, `GF_FAST`, `GF_ANTI_SURF`, `PATTERN`, `CIRCULAR`, `LINEAR`, `HEAD_ON`), real-fire gun selection after warmup, and adaptive energy management (distance/hit-rate scaling, lead pressing, low-energy conservation, no-overkill capping, non-self-disable guard).
- Sparred 25 rounds per orientation (50 rounds each) against custom test bots:
  - vs `spar.SparOscillator*`: 50–0 (3547/3509 vs 10/54)
  - vs `spar.SparGuessFactor*`: 48–2 (3930/3598 vs 318/534)
  - vs `spar.SparSurfer*`: 49–1 (3933/3865 vs 503/606)

## [1.0.0] - 2026-12-06 01:20 IST — Milestones 6 & 7: Final Sample Benchmarks & Submission Freeze
- Completed full 450-round (25 rounds x 2 orientations x 9 opponents) final benchmark suite against all Robocode Classic 1.13.0 sample robots: **450–0**, 0 errors.
- Finalized `submission/README.md`, `work/TEST_LOG.md`, and `work/FINAL_REPORT.md`.
- Confirmed zero-warning compilation (`javac -Xlint:all`), JSON validation, and static screening (`blocking_count: 0`, `review_count: 0`).
