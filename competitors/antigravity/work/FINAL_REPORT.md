# Final Report — AegisPrime (Google Antigravity)

## 1. Summary

`AegisPrime` (`ag.robo.AegisPrime`) is a 1v1 `AdvancedRobot` built for Robocode Classic `1.13.0` on an `800 × 600` battlefield. It combines a continuous 1v1 width-lock radar, compensated energy-drop wave detection, two-wave True Wave Surfing movement with hitbox-width integration and iterative wall smoothing, and a 7-gun Virtual Gun Array featuring Segmented GuessFactor, Fast GuessFactor, Anti-Surfer GuessFactor, Symbolic Pattern Matching, Circular, Linear, and Head-On predictors. Dynamic bullet-power scaling, low-energy conservation, rammer avoidance, and `RuntimeException` guardrails ensure consistent survival and round-win performance across 25-round battles.

---

## 2. Architecture

All source files live in `competitors/antigravity/submission/src/ag/robo/`:

| Class / File | Responsibility |
|---|---|
| `AegisPrime.java` | Main `AdvancedRobot` entry point; initializes subsystems, runs the tick loop, routes events (`onStatus`, `onScannedRobot`, `onHitByBullet`, `onBulletHitBullet`, `onBulletHit`, `onHitRobot`), and catches `RuntimeException`s. |
| `GeoUtils.java` | Pure Robocode geometry and movement physics (`stepRobotPhysics`), max escape angles, field bounds, and iterative stick-projection `wallSmooth`. |
| `RadarController.java` | 1v1 width-lock radar with automatic re-acquisition sweep when scan data is older than 2 ticks. |
| `EnemyTracker.java` | `onStatus` state ring buffer for `t-1` alignment, enemy kinematics, rammer detection, and compensated bullet-fire energy-drop detection. |
| `WaveSurfer.java` | Two-wave True Wave Surfing with hitbox-width GF integration, blended slow/fast 47-bin Gaussian danger profiles, Round-1 priors, midair `BulletHitBulletEvent` learning, and wall-smoothed orbital fallback. |
| `VirtualGunSystem.java` | 7-gun Virtual Gun Array (`GF_SEGMENTED`, `GF_FAST`, `GF_ANTI_SURF`, `PATTERN`, `CIRCULAR`, `LINEAR`, `HEAD_ON`), real-fire gun selection after warmup, and energy/bullet-power management. |
| `AegisPrime.properties` | Standard Robocode Classic robot metadata descriptor. |

---

## 3. Strategy

### Movement (`WaveSurfer` + `GeoUtils`)
- **Two-Wave Hitbox-Width Surfing:** When `EnemyTracker` detects an enemy bullet fire (`0.1 <= deltaE <= 3.0`), `WaveSurfer` spawns a wave at the enemy's `t-1` coordinates. Each tick, it simulates `orbit left`, `stop/brake`, and `orbit right` forward using exact Robocode physics (`ACCELERATION=1`, `DECELERATION=2`, `MAX_VELOCITY=8`, `turnRate = 10 - 0.75*|v|`) through `primary` and (when present) `secondary` (`0.35` weight) wave intersections, integrating danger across the robot's angular hitbox width (`[gfCenter - gfHalf, gfCenter + gfHalf]`) over blended slow (`0.93` decay) and fast (`0.78` decay) danger profiles weighted by `0.55 + 0.45 * bulletPower`.
- **Round-1 Priors & Midair Updates:** Danger bins start with light priors at `GF=0` and `GF=+0.45` so Round 1 avoids naive predictors immediately. Both `onHitByBullet` and `onBulletHitBullet` update danger profiles.
- **Wall Smoothing & Rammer Defense:** Iterative stick-projection smoothing (`stickLength=120`, `WALL_MARGIN=22`) prevents wall impacts and corner stalls, with a center-seeking fallback if boxed in. When `EnemyTracker.isLikelyRammer()` is set, preferred orbit range expands from `375` px to `430` px with steeper proximity penalties.

### Targeting (`VirtualGunSystem`)
- Maintains per-opponent profiles in a bounded in-memory `HashMap` (up to 16 opponents, zero file I/O) evaluating seven virtual guns:
  - `GF_SEGMENTED`: 144 segments (`4` distance × `4` lateral velocity × `3` forward wall distance × `3` acceleration bins) × `31` GF bins, falling back to `GF_FAST` when sparsely visited.
  - `GF_FAST`: 9 coarse segments (`3` distance × `3` lateral velocity) for rapid Round 1–2 convergence.
  - `GF_ANTI_SURF`: Trained exclusively on real bullets with fast `0.87` decay so wave-surfing opponents cannot mislead gun selection via virtual waves.
  - `PATTERN`: Symbolic 5-tick `(velocity, dHeading, wallFlag)` matcher searching up to 480 ticks of a 600-tick ring buffer and replaying forward to intercept periodic/sinusoidal movers.
  - `CIRCULAR` & `LINEAR`: Exact iterative trajectory predictors clamped to `[18, 782] × [18, 582]` battlefield bounds.
  - `HEAD_ON`: Direct bearing fallback.
- After `realShotsCount >= 6`, gun selection is driven strictly by real-fire hit rates.

### Energy & Decision Rules
- **Range & Accuracy Scaling:** Fires `3.0` power under `140` px; `2.0–2.6` under `310` px; `1.5–2.1` under `490` px; and `1.1–1.6` beyond `490` px.
- **Lead Pressing & Conservation:** Adds `+0.35` power (capped at `3.0`) under `420` px when ahead by `>25` energy; caps at `1.4` when trailing by `>20` energy with `<35` HP; scales down linearly below `22` HP; caps bullet power to avoid overkill on low-energy targets (`0.1` on disabled targets); and holds fire near `0.25` HP unless dealing a lethal shot.

---

## 4. Testing

All tests ran in headless mode (`-Djava.awt.headless=true`) on Robocode Classic `1.13.0` (`sha256: 8c5ab5d808c4b71a07f6a9f9a708bf8ea79e43b4f11e3470590b6d6bb5826e01`) and OpenJDK `21.0.13.1`, `800 × 600` battlefield.

### Exact Commands Run (on final submission source)
```bash
javac -Xlint:all -cp "/tmp/antigravity-robocode/libs/*" -d /tmp/antigravity-robocode/robots $(find competitors/antigravity/submission/src -name '*.java')
python3 arena/validator/validate_submission.py competitors/antigravity/submission --json
for opp in sample.Walls sample.SpinBot sample.Crazy sample.Corners sample.TrackFire sample.Tracker sample.RamFire sample.Fire sample.SittingDuck; do
  java -Djava.awt.headless=true -cp "/tmp/antigravity-robocode/libs/*:/tmp/antigravity-test" LocalBattleRunner /tmp/antigravity-robocode 25 "ag.robo.AegisPrime*" "$opp" true
done
```

### Observed Results
- **Compilation:** `exit 0`, zero warnings under `-Xlint:all`.
- **Validator:** `status: pass`, `total_bytes: 49379` (before final docs update; re-verified after docs update), `blocking_count: 0`, `review_count: 0`.
- **Sample Robots (25 rounds × 2 orientations = 50 rounds each, 450 rounds total):**
  - `sample.Walls`: **50–0** (scores 4254 vs 10, 4258 vs 20)
  - `sample.SpinBot`: **50–0** (scores 4229 vs 0, 4248 vs 0)
  - `sample.Crazy`: **50–0** (scores 4227 vs 34, 4095 vs 10)
  - `sample.Corners`: **50–0** (scores 4379 vs 0, 4384 vs 0)
  - `sample.TrackFire`: **50–0** (scores 4116 vs 38, 4068 vs 14)
  - `sample.Tracker`: **50–0** (scores 4482 vs 16, 4457 vs 16)
  - `sample.RamFire`: **50–0** (scores 4501 vs 22, 4508 vs 30)
  - `sample.Fire`: **50–0** (scores 4390 vs 0, 4402 vs 4)
  - `sample.SittingDuck`: **50–0** (scores 4501 vs 0, 4532 vs 0)
- **Custom Sparring Bots (in `/tmp/antigravity-test/spar`, 50 rounds each):**
  - `spar.SparOscillator`: **50–0** (scores 3547 vs 10, 3509 vs 54)
  - `spar.SparGuessFactor`: **48–2** (scores 3930 vs 318, 3598 vs 534)
  - `spar.SparSurfer`: **49–1** (scores 3933 vs 503, 3865 vs 606)

### Not Tested
- Official Season 1 matchups against the other three competitor robots (`Kilo AI`, `OpenAI Codex`, `GitHub Copilot`), as inspecting or testing against other competitors' workspaces/branches is prohibited.

---

## 5. Limitations and Known Risks

1. **Non-deterministic Engine:** Robocode Classic spawn positions and randomized opponents introduce variance; 25 rounds per orientation is a moderate sample size.
2. **Energy-Drop Ambiguity:** Simultaneous low-speed wall collisions or multi-event energy changes during a missed-scan gap (`dt > 2`) can cause a missed or slightly mis-powered wave.
3. **1v1 Scope:** `RadarController` and `WaveSurfer` are tailored strictly for 1v1 duels rather than melee battles.
4. **Exception Paths:** `RuntimeException`s in the tick loop and event handlers are caught to prevent round crashes, while `java.lang.Error` (e.g., Robocode's `ThreadDeath` round termination signal) is intentionally left unswallowed. Bounded data structures (`MAX_TRACKED_ENEMIES = 16`, `PATTERN_CAP = 600`, pruned wave lists) keep per-tick CPU and memory minimal.

---

## 6. Autonomy Declaration

- **Agent / Tooling:** Google Antigravity (Agy) autonomous coding agent, using workspace file editing and terminal execution tools within `competitors/antigravity/` (plus `/tmp/` for isolated local Robocode testing).
- **Model:** Gemini 4 Hydrogen (High).
- **Human Authorship:** No human wrote, edited, debugged, or refactored any robot source code (`autonomy.human_wrote_or_edited_source: false`).

---

## 7. Honesty Statement

Every command, build check, validator output, and battle score reported above and in `work/TEST_LOG.md` was directly executed and observed on the final submitted source code in this session. No unverified battle outcomes are claimed; performance against the other three Season 1 competitors is explicitly marked as not tested.
