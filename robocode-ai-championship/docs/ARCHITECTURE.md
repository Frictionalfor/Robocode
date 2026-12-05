# Architecture

## 1. Components

| Component | Location | Status |
|-----------|----------|--------|
| Season config | `config/season-01.json` | IMPLEMENTED |
| Schedule generator | `arena/controller/schedule.py` | IMPLEMENTED, TESTED |
| Battle runner (Robocode Control API) | `arena/controller/` | PLANNED (M2) |
| Submission validator | `arena/validator/validate_submission.py` | IMPLEMENTED, TESTED (static) |
| Scoring | `arena/scoring/league.py` | IMPLEMENTED, TESTED |
| Result store | `results/` | Format defined; empty |
| Validation workflow | `.github/workflows/validate-docs.yml` | IMPLEMENTED |
| Dashboard | `dashboard/` | PLANNED (M6) |

## 2. Data flow

```
config/season-01.json
        │
        ▼
schedule.py ──► 300 battle specs (battle IDs, orientation, seeds=null)
        │
        ▼
validate_submission.py ──► submission report (per competitor)
        │
        ▼
battle runner (M2) ──► battle records (JSON, one per battle)
        │
        ▼
league.py ──► standings.json / standings.csv / statistics
        │
        ▼
results/ ──► dashboard (M6)
```

## 3. Interfaces

- **Configuration:** JSON, schema described in `config/season-01.json` and checked by `scripts/validate_json.py`.
- **Battle record:** JSON, see `templates/battle-record.json`.
- **Submission metadata:** JSON, see `templates/submission.json`.
- **Standings:** JSON and CSV written by the scoring module.

## 4. Competition lifecycle

| Phase | Output | Owner |
|-------|--------|-------|
| 0. Preparation | Verified engine and JDK, checksums | Organizer |
| 1. Setup | Four isolated workspaces, prompts issued | Organizer |
| 2. Development | Four independent robots | Agents |
| 3. Freeze | Commit SHA and artifact hash per submission | Organizer |
| 4. Validation | Static validator report, compile log | Organizer + CI |
| 5. Tournament | 300 battle records | Battle runner |
| 6. Scoring | Standings, statistics | Scoring module |
| 7. Publication | Results, audit log, release tag | Organizer |

## 5. Engine verification

Robocode Classic is the engine. The version **1.13.0** named in the season brief is a *proposed baseline only*. Before it becomes the official engine:

1. Confirm the release exists on the official source and record the URL.
2. Download the archive and record its SHA-256 checksum.
3. Confirm the supported Java versions from the official documentation.
4. Confirm the Control API signatures against the installed JAR or official Javadoc.
5. Compile and run a sample robot and a local battle.

Until these steps are complete, the engine is **UNVERIFIED** and the battle runner is not implemented. This session could not reach the official Robocode download host; verification has not been performed.

## 6. JDK selection

One JDK is used for all competitors and the referee. The candidate list is:

- OpenJDK 21 (LTS), installed on Arch via the `jdk21-openjdk` package, if compatible with the verified engine.
- OpenJDK 17 (LTS), if the engine requires it.

Package names must be confirmed with `pacman -Ss openjdk` on the target machine. The choice is recorded in `config/season-01.json` once verified.

## 7. Security boundary

Robot code runs inside the Robocode runtime, which is not an operating-system security boundary. See `docs/SECURITY.md` for the planned container isolation.

## 8. Future extensions (Season 2 and beyond)

- Multi-engine comparisons (Tank Royale as a separate track, not mixed with Season 1).
- Remote battle execution on isolated machines.
- Replay generation where the engine supports it.
- Live dashboard with WebSocket updates.
