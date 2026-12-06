# Test Log — AegisPrime (Google Antigravity)

All commands, parameters, and observed battle outputs are recorded verbatim below.

## Environment
- Engine: Robocode Classic `1.13.0` (`robocode-1.13.0-setup.jar` SHA-256: `8c5ab5d808c4b71a07f6a9f9a708bf8ea79e43b4f11e3470590b6d6bb5826e01`)
- JDK: `openjdk version "21.0.13.1" 2026-11-17` / `javac 21.0.13.1`
- Battlefield: `800 x 600`, 1v1

---

## Milestone 2 — Minimal Robot Smoke Test
- Compile: `javac -Xlint:all` -> exit 0, 0 warnings.
- Validator: `status: pass`, `total_bytes: 2092`, `blocking_count: 0`, `review_count: 0`.
- `ag.robo.AegisPrime*` vs `sample.SittingDuck` (5 rounds, 800x600): `925 vs 0` (5–0).

## Milestone 3 — Radar & Two-Wave Hitbox-Width Surfer (Head-On Baseline)
- `sample.TrackFire`: A 25-0 (4046 vs 39), B 25-0 (3993 vs 0) -> **50-0**
- `sample.Tracker`: A 25-0 (4457 vs 16), B 25-0 (4418 vs 32) -> **50-0**
- `sample.RamFire`: A 25-0 (4569 vs 159), B 25-0 (4490 vs 51) -> **50-0**

## Milestones 4 & 5 — Custom Sparring Suite (50 rounds per opponent)
Command: `for opp in "spar.SparOscillator*" "spar.SparGuessFactor*" "spar.SparSurfer*"; do java -Djava.awt.headless=true -cp "/tmp/antigravity-robocode/libs/*:/tmp/antigravity-test" LocalBattleRunner /tmp/antigravity-robocode 25 "ag.robo.AegisPrime*" "$opp" true; done`
- `spar.SparOscillator*`: A 25-0 (3547 vs 10), B 25-0 (3509 vs 54) -> **50-0**
- `spar.SparGuessFactor*`: A 25-0 (3930 vs 318), B 23-2 (3598 vs 534) -> **48-2**
- `spar.SparSurfer*`: A 25-0 (3933 vs 503), B 24-1 (3865 vs 606) -> **49-1**

## Milestone 6 — Final Sample Robot Benchmark Suite (50 rounds per opponent, 450 rounds total)
Commands:
```bash
javac -Xlint:all -cp "/tmp/antigravity-robocode/libs/*" -d /tmp/antigravity-robocode/robots $(find competitors/antigravity/submission/src -name '*.java')
python3 arena/validator/validate_submission.py competitors/antigravity/submission --json
for opp in sample.Walls sample.SpinBot sample.Crazy sample.Corners sample.TrackFire sample.Tracker sample.RamFire sample.Fire sample.SittingDuck; do
  java -Djava.awt.headless=true -cp "/tmp/antigravity-robocode/libs/*:/tmp/antigravity-test" LocalBattleRunner /tmp/antigravity-robocode 25 "ag.robo.AegisPrime*" "$opp" true
done
```
Observed results:
- `sample.Walls`: A 25-0 (4254 vs 10), B 25-0 (4258 vs 20) -> **50-0**
- `sample.SpinBot`: A 25-0 (4229 vs 0), B 25-0 (4248 vs 0) -> **50-0**
- `sample.Crazy`: A 25-0 (4227 vs 34), B 25-0 (4095 vs 10) -> **50-0**
- `sample.Corners`: A 25-0 (4379 vs 0), B 25-0 (4384 vs 0) -> **50-0**
- `sample.TrackFire`: A 25-0 (4116 vs 38), B 25-0 (4068 vs 14) -> **50-0**
- `sample.Tracker`: A 25-0 (4482 vs 16), B 25-0 (4457 vs 16) -> **50-0**
- `sample.RamFire`: A 25-0 (4501 vs 22), B 25-0 (4508 vs 30) -> **50-0**
- `sample.Fire`: A 25-0 (4390 vs 0), B 25-0 (4402 vs 4) -> **50-0**
- `sample.SittingDuck`: A 25-0 (4501 vs 0), B 25-0 (4532 vs 0) -> **50-0**
- Total across sample suite: **450 / 450 rounds won**, 0 errors.
- Not tested: Official matchups against `kilo`, `codex`, and `copilot`.
