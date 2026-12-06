# Changelog

- 2026-12-05 — Started from exact baseline `e1a027b62fe2827f4f983792d60def2c66bb5a3988f1b92145811e05f7eee17d`; wrote architecture and schedule plan.
- 2026-12-05 — Implemented `codex.OrbitSentinel`, its metadata, and a local Control API runner under `work/`. Chose an independent radar/gun, range-controlled lateral movement, and bounded turn-rate prediction.
- 2026-12-05 — Compiled the robot and runner with JDK 21; the first five-round local battle against `sample.SittingDuck` completed without errors.
- 2026-12-05 — Ran 25-round battles against SpinBot, TrackFire, RamFire, Walls, Tracker, VelociRobot, Crazy, and Corners. Repeated SpinBot once to check run variation. Detailed scores are in `TEST_LOG.md`.
- 2026-12-05 — Tested both local class orders across the public sample matrix and added `Target`, `Fire`, `MyFirstRobot`, `MyFirstJuniorRobot`, and `PaintingRobot` cases.
- 2026-12-05 — Read the public sample `Target` description after lower results there. Reset predicted turn rate on near-zero-velocity scans; repeat tests improved Target outcomes from 18/19 to 22/23 round wins while SpinBot, TrackFire, Corners, and SittingDuck remained strong.
- 2026-12-05 — Re-ran the final source across all 14 installed public sample types in both class orders. OrbitSentinel won at least 22/25 in every run; no battle errors occurred.
- 2026-12-05 — Recompiled final source without lint warnings and passed the organizer submission validator. Updated README, test log, and final report. Provenance remains unset until freeze.
