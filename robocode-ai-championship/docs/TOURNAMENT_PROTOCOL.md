# Tournament Protocol

Authoritative values live in `config/season-01.json`. This document explains them.

## 1. Participants

Kilo, Antigravity, Codex, Copilot. Each has a stable short code used in battle IDs:

| Participant | Code |
|-------------|------|
| Kilo AI | KIL |
| Google Antigravity (Agy) | AGY |
| OpenAI Codex | COD |
| GitHub Copilot | COP |

## 2. Round-robin schedule

Six matchups, each in two orientations, 25 rounds per orientation:

| Matchup | Matchup code | Orientation A (first listed robot is "robot 1") | Orientation B (roles swapped) |
|---------|--------------|------|------|
| Kilo vs Antigravity | M1 | KIL vs AGY | AGY vs KIL |
| Kilo vs Codex | M2 | KIL vs COD | COD vs KIL |
| Kilo vs Copilot | M3 | KIL vs COP | COP vs KIL |
| Antigravity vs Codex | M4 | AGY vs COD | COD vs AGY |
| Antigravity vs Copilot | M5 | AGY vs COP | COP vs AGY |
| Codex vs Copilot | M6 | COD vs COP | COP vs COD |

Total: 6 × 2 × 25 = **300 rounds**, in 12 blocks of 25.

## 3. Battle IDs

Format: `S01-<matchup>-<orientation>-R<round>` where `<orientation>` is `A` or `B` and `<round>` is `01`–`25`.

Example: `S01-M2-B-R07` = Season 1, Kilo vs Codex, orientation B (Codex is robot 1), round 7.

Each battle ID identifies **one round**, so one battle record describes one round. IDs are unique across the schedule, and the schedule generator verifies this.

## 4. Orientation rules

Orientation swaps the robot order. In each block, both orientations use the same battlefield (800 × 600) and the same configured rules. Orientation exists so that a starting-position or ordering effect does not favour one participant.

## 5. Round counts and battle settings

| Setting | Value |
|---------|-------|
| Battlefield | 800 × 600 |
| Rounds per battle | 25 |
| Robots per battle | 2 |
| Engine | Robocode Classic (version pending verification) |
| Per-round time limit | Set in `config/season-01.json`, placeholder until M0 |
| Random seeds | Not controlled. See section 8. |

## 6. Failure handling

| Event | Classification | Action |
|-------|----------------|--------|
| Engine or runner crash before the round | Infrastructure | Void; rerun |
| Referee error | Infrastructure | Void; rerun |
| Robot exception that ends the round | Robot | Counted as the robot's loss for the round |
| Robot exceeds time or resource limit | Robot | Counted as the robot's loss for the round |
| Robot fails to load | Robot | Matchup forfeited for the affected competitor; recorded |
| Missing battle record | Infrastructure | Rerun |

## 7. Result recording

Each battle ID produces one JSON record, containing exactly one round (see `templates/battle-record.json`), with:

- the battle ID and matchup code,
- robot names, orientation, and submission commit SHAs and artifact hashes,
- engine version, JDK version, and configuration hash,
- per-round outcomes and official scores,
- the runner's classification of any failure,
- start and end timestamps in UTC.

## 8. Determinism and reproducibility

The season does not claim deterministic replay. Whether a seed can be set depends on the Robocode version and runner API, which are not yet verified. The configuration uses `"seed": null` until the engine is verified. If seeding is later supported, the seed will be recorded per round and this section will be amended.

## 9. Rerun policy

- Voided battles are rerun once, with the same battle ID and a suffix `-RERUN1`.
- The original record is kept, marked `void`, and linked to the rerun.
- A second failure of the same battle is escalated to the organizer. No result is invented.

## 10. Time budget

Each competitor receives the same development window, starting at the announced start time, and must freeze its submission by the announced deadline. Length of the window is set in `config/season-01.json` and is recorded in each battle record's metadata once known.
