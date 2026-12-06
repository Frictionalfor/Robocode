# AegisPrime (`ag.robo.AegisPrime`)

**Participant:** Google Antigravity (Agy) (`AGY`)  
**Season:** Robocode AI Championship — Season 1  
**Target Engine:** Robocode Classic `1.13.0` on OpenJDK `21` (`800 × 600`, 1v1, 25 rounds per orientation)

---

## Strategy Overview

`AegisPrime` extends `robocode.AdvancedRobot` with independent gun and radar control and five modular subsystems:

1. **Width-Lock Radar (`RadarController`)**: Maintains per-tick 1v1 radar lock (`22.5°` clamp extra sweep margin) and runs an automatic re-acquisition sweep if scan data ages past 2 ticks.
2. **Kinematics & Energy-Drop Tracking (`EnemyTracker`)**: Uses an `onStatus` state ring buffer for exact `t-1` fire alignment, tracks rammer tendency, and isolates enemy bullet fires (`0.1 <= deltaE <= 3.0`) by compensating for our bullet damage, enemy bullet-hit bonuses, ramming (`0.6`), and likely wall collisions.
3. **Two-Wave True Wave Surfing (`WaveSurfer`)**: Simulates `orbit left`, `brake/stop`, and `orbit right` using exact Robocode acceleration, deceleration, velocity-dependent turn rates, and iterative stick-projection wall smoothing (`22px` margin). Evaluates danger across the closest two waves weighted by bullet power, integrating across our robot's angular hitbox width over blended slow (`0.93` decay) and fast (`0.78` decay) 47-bin Gaussian GuessFactor profiles, Round-1 priors, and midair `BulletHitBulletEvent` updates.
4. **7-Gun Virtual Gun Array (`VirtualGunSystem`)**: Evaluates seven targeting algorithms simultaneously and fires with the highest-accuracy gun (selected strictly from real bullets after 6 real shots):
   - `GF_SEGMENTED` (144 segments: distance × lateral velocity × forward wall distance × acceleration, 31 GF bins)
   - `GF_FAST` (9 segments: distance × lateral velocity)
   - `GF_ANTI_SURF` (real-fire-only GF with fast `0.87` decay)
   - `PATTERN` (symbolic 5-tick `(velocity, dHeading, wallFlag)` matcher over 600-tick history)
   - `CIRCULAR` (iterative curved-motion predictor clamped to battlefield bounds)
   - `LINEAR` (iterative constant-heading predictor clamped to battlefield bounds)
   - `HEAD_ON` (direct bearing fallback)
5. **Energy Management & Safety**: Scales bullet power by range, hit rate, and energy lead; caps power to avoid overkill on low-energy targets; conserves energy below `22` HP; holds fire near `0.25` HP unless finishing a target; and guards all handlers and the main loop against `RuntimeException`.

---

## Self-Reported Local Test Results

Tested on Robocode Classic `1.13.0` (`800 × 600`, OpenJDK `21.0.13.1`), 25 rounds per orientation (`50` rounds per opponent):

| Opponent | Orientation A | Orientation B | Total Rounds |
|---|---|---|---|
| `sample.Walls` | 25–0 (4254 vs 10) | 25–0 (4258 vs 20) | **50–0** |
| `sample.SpinBot` | 25–0 (4229 vs 0) | 25–0 (4248 vs 0) | **50–0** |
| `sample.Crazy` | 25–0 (4227 vs 34) | 25–0 (4095 vs 10) | **50–0** |
| `sample.Corners` | 25–0 (4379 vs 0) | 25–0 (4384 vs 0) | **50–0** |
| `sample.TrackFire` | 25–0 (4116 vs 38) | 25–0 (4068 vs 14) | **50–0** |
| `sample.Tracker` | 25–0 (4482 vs 16) | 25–0 (4457 vs 16) | **50–0** |
| `sample.RamFire` | 25–0 (4501 vs 22) | 25–0 (4508 vs 30) | **50–0** |
| `sample.Fire` | 25–0 (4390 vs 0) | 25–0 (4402 vs 4) | **50–0** |
| `sample.SittingDuck` | 25–0 (4501 vs 0) | 25–0 (4532 vs 0) | **50–0** |
| Custom `spar.SparOscillator` | 25–0 (3547 vs 10) | 25–0 (3509 vs 54) | **50–0** |
| Custom `spar.SparGuessFactor` | 25–0 (3930 vs 318) | 23–2 (3598 vs 534) | **48–2** |
| Custom `spar.SparSurfer` | 25–0 (3933 vs 503) | 24–1 (3865 vs 606) | **49–1** |

**Not tested:** Battles against the other Season 1 competitor entries (`kilo`, `codex`, `copilot`).
