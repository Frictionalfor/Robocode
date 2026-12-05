# Audit log

Record every organizer action that affects fairness or results. Newest entries at the bottom.

| Date (UTC) | Action | Actor | Evidence |
|------------|--------|-------|----------|
| 2026-12-05 | Repository skeleton, rules, documentation, season configuration, schedule generator, static validator, scoring module, and unit tests created | Organizer draft | Commit: pending (not yet committed) |

## Engine and JDK verification

| Item | Value | Status |
|------|-------|--------|
| Robocode Classic version | 1.13.0 (proposed) | UNVERIFIED |
| Official download source URL | not recorded | UNVERIFIED |
| Engine archive SHA-256 | not recorded | UNVERIFIED |
| JDK version | not selected | UNVERIFIED |
| Shared documentation pack SHA-256 | not recorded | UNVERIFIED |

## Participant availability

| Participant | Feature confirmed | Plan / product | Status |
|-------------|-------------------|----------------|--------|
| Kilo AI | not checked | not recorded | Pending |
| Google Antigravity (Agy) | not checked | not recorded | Pending |
| OpenAI Codex | not checked | not recorded | Pending |
| GitHub Copilot | not checked | not recorded | Pending |

## M0 — Environment and engine verification (2026-12-05)

**Actor:** Kiro (organizer session)  
**Date (UTC):** 2026-12-05

### Commands run and outputs

| Command | Result |
|---------|--------|
| `python3 -m unittest discover -s arena/tests -t . -v` | 33 tests passed, 0 failures |
| `python3 scripts/validate_json.py` | `checked 3 JSON files; 0 failure(s)` |
| `python3 scripts/check_docs.py` | `documentation check: 0 problem(s)` |
| `python3 arena/controller/schedule.py --config config/season-01.json --out /tmp/schedule.json` | `wrote 300 battle specs to /tmp/schedule.json` |
| `java -version` | `openjdk version "21.0.13.1" 2026-11-17` |
| `javac -version` | `javac 21.0.13.1` |
| `python3 --version` | `Python 3.14.10` |
| `git --version` | `git version 2.56.1` |
| `curl -L -o robocode-1.13.0-setup.jar https://github.com/robo-code/robocode/releases/download/v1.13.0/robocode-1.13.0-setup.jar` | Downloaded 21 MB, HTTP 200 |
| `sha256sum /home/frictional/robocode-1.13.0-setup.jar` | `8c5ab5d808c4b71a07f6a9f9a708bf8ea79e43b4f11e3470590b6d6bb5826e01` |

### Engine verification

| Item | Value | Source |
|------|-------|--------|
| Engine | Robocode Classic 1.13.0 | GitHub release tag `v1.13.0`, published 2026-12-02 |
| Official download URL | `https://github.com/robo-code/robocode/releases/download/v1.13.0/robocode-1.13.0-setup.jar` | `https://api.github.com/repos/robo-code/robocode/releases/tags/v1.13.0` |
| SHA-256 | `8c5ab5d808c4b71a07f6a9f9a708bf8ea79e43b4f11e3470590b6d6bb5826e01` | `sha256sum` run in this session |
| Java requirement (official docs) | "Java 8 or newer must be installed on your system." | `https://robocode.sourceforge.io/docs/ReadMe.html` (updated January 2026) |
| Java 21 explicitly listed? | No — docs say "Java 8 or newer" with no upper bound stated | Same source |
| Security note in docs | "As of version 1.10.1 (June 2025), Robocode has been refactored to support Java 24 and newer versions, even after the retirement of the Security Manager in Java 24." | Same source |

### Control API signatures (from Javadoc embedded in `robocode-1.13.0-setup.jar`)

Class: `robocode.control.RobocodeEngine`

**Constructors:**
- `RobocodeEngine()`
- `RobocodeEngine(File robocodeHome)`
- `RobocodeEngine(IBattleListener listener)`
- `RobocodeEngine(File robocodeHome, RobocodeListener listener)` *(deprecated since 1.6.2)*
- `RobocodeEngine(RobocodeListener listener)` *(deprecated since 1.6.2)*

**Key methods:**
- `void runBattle(BattleSpecification battleSpecification)`
- `void runBattle(BattleSpecification battleSpecification, boolean waitTillOver)`
- `void runBattle(BattleSpecification battleSpecification, String initialPositions, boolean waitTillOver)`
- `void runBattle(BattleSpecification battleSpecification, String initialPositions, boolean waitTillOver, boolean enableRecording)`
- `void addBattleListener(IBattleListener listener)`
- `void removeBattleListener(IBattleListener listener)`
- `RobotSpecification[] getLocalRepository()`
- `RobotSpecification[] getLocalRepository(String selectedRobots)`
- `void setVisible(boolean visible)`
- `void close()`
- `void abortCurrentBattle()`
- `void abortCurrentBattle(boolean waitTillEnd)`
- `void waitTillBattleOver()`
- `String getVersion()`
- `static void setLogMessagesEnabled(boolean enable)`
- `static void setLogErrorsEnabled(boolean enable)`

Source: Javadoc extracted from `robocode-1.13.0-setup.jar` at path `javadoc/robocode/control/RobocodeEngine.html`

### JDK

OpenJDK 21.0.13.1 installed and verified on the target machine. Java 21 is within the "Java 8 or newer" range stated by official docs. No upper bound restriction found.

### Updated files

- `config/season-01.json`: `engine.source_url`, `engine.sha256`, `engine.version_status`, `jdk.version`, `jdk.version_status` updated to VERIFIED values.

## M1 — Sample battle smoke test — TESTED on Arch, JDK 21.0.13.1

**Actor:** Kiro (organizer session)  
**Date (UTC):** 2026-12-05  
**Status: TESTED on Arch, JDK 21.0.13.1** — single run; not VERIFIED

> **Note (2026-12-05):** Earlier wrong entries for M1 have been removed.

### Environment

| Item | Value |
|---|---|
| Machine | Arch Linux (`linux`, bash) |
| JDK | `openjdk version "21.0.13.1" 2026-11-17` |
| ROBOCODE_HOME | `/home/frictional/robocode-1.13.0` |
| Setup JAR SHA-256 | `8c5ab5d808c4b71a07f6a9f9a708bf8ea79e43b4f11e3470590b6d6bb5826e01` |

### Battle parameters

| Parameter | Value |
|---|---|
| Robot 1 | `sample.Corners` |
| Robot 2 | `sample.SittingDuck` |
| Rounds | 5 |
| Battlefield | 800×600 |

### Commands run (from `arena/scripts/m1/`)

```
export ROBOCODE_HOME=/home/frictional/robocode-1.13.0

javac -cp "$ROBOCODE_HOME/libs/*" -d . RunSample.java
# exit 0, no warnings

java -Djava.awt.headless=true -cp "$ROBOCODE_HOME/libs/*:." RunSample "$ROBOCODE_HOME" | tee arch-run.log
# exit 0
```

### arch-run.log (full output)

```
BATTLE COMPLETED
  rank 1: sample.Corners                  score=901  firsts=5
  rank 2: sample.SittingDuck              score=0  firsts=0
M1 PASSED
```

### Result

`sample.Corners` placed rank 1 (score 901, 5 round wins out of 5).  
`sample.SittingDuck` placed rank 2 (score 0, 0 round wins).  
Exit code: 0. No battle errors.

JDK 21.0.13.1 + Robocode Classic 1.13.0 confirmed functional headlessly on Arch Linux. Control API
(`RobocodeEngine`, `BattleSpecification`, `BattleAdaptor`, `BattleResults`) exercised successfully.

## Organizer decisions (2026-12-05)

**Actor:** Organizer  
**Date (UTC):** 2026-12-05

### Scoring confirmed

`docs/SCORING.md` status changed from PROPOSED to CONFIRMED (2026-12-05) by organizer.  
Matchup rule confirmed: win = more round wins than the opponent across 50 rounds (25 per orientation).

### Development window

| Item | Value |
|---|---|
| Window | 2 hours |
| Start (UTC) | 2026-12-05T19:45:00Z |
| Start (IST) | 2026-12-06T01:15:00+05:30 (6 December 2026, 01:15 IST) |
| Freeze (UTC) | 2026-12-05T21:45:00Z |
| Freeze (IST) | 2026-12-06T03:15:00+05:30 (6 December 2026, 03:15 IST) |

### Participant availability

| Participant | Status | Plan / product |
|---|---|---|
| Kilo AI | AVAILABLE | not specified by organizer |
| Google Antigravity (Agy) | AVAILABLE | not specified by organizer |
| OpenAI Codex | AVAILABLE | not specified by organizer |
| GitHub Copilot | AVAILABLE | not specified by organizer |

### JDK decision

JDK 21 chosen for all participants and the referee.

Evidence: OpenJDK 21.0.13.1 installed on Arch Linux; `java -version` and `javac -version` confirmed 2026-12-05; M1 sample battle (`sample.Corners` vs `sample.SittingDuck`, 5 rounds, 800×600) ran to completion with exit 0 — full output in `arena/scripts/m1/arch-run.log`.

`config/season-01.json` `jdk.version_status` set to `DOCUMENTED-AND-RUN`: official docs say "Java 8 or newer"; Java 21 is not listed explicitly but is within that range and a live battle confirmed it functional.

## Baseline commit (2026-12-05)

**Actor:** Organizer  
**Date (UTC):** 2026-12-05

| Item | Value |
|---|---|
| Commit SHA | `62f3d0f2b03257a4ef61edbb94f7ee5d8cf736e6a13c9b6d11d2b5632fa031e8` |
| SHA note | Amended once before start; the amended commit is the baseline |
| Message | `Season 1 baseline: rules, config, tooling, M0/M1 evidence` |
| Branch | `main` |
| Command | `git log -1 --format=%H` |

This is the commit all four competitor workspaces must start from. All four clones must show this SHA before development begins (see `docs/AGENT_SETUP.md` section 1).

Competitor workspace layout created at this commit:
- `competitors/kilo/submission/src/`, `competitors/kilo/work/` + empty scaffold files
- `competitors/antigravity/submission/src/`, `competitors/antigravity/work/` + empty scaffold files
- `competitors/codex/submission/src/`, `competitors/codex/work/` + empty scaffold files
- `competitors/copilot/submission/src/`, `competitors/copilot/work/` + empty scaffold files

## Organizer error — early start (2026-12-06)

**Actor:** Organizer  
**Date (UTC):** 2026-12-05 (discovered 2026-12-06 IST)

All four agents were given early access before the official start time. File timestamp analysis showed that kilo, antigravity, and copilot all wrote source and submission files before the announced start of 2026-12-05T19:00:00Z (00:30 IST, 6 Dec). The earlier workspace contents are preserved in the evidence archive below. The earlier work is void and is not part of Season 1 results.

### Evidence archive

| Item | Value |
|---|---|
| Archive path | `/home/frictional/season1-evidence/prestart-competitors-20261205T193146Z.tar.gz` |
| SHA-256 | `a5e4d12682c4da924c4eac60d7453aa807b9e77bb60dc294a1c529ff23c46572` |
| Entries (`tar tzf … \| wc -l`) | 422 |
| Created (UTC) | 2026-12-05T19:31:46Z |
| Command | `tar czf "$ARCHIVE" competitors` from `~/RoboCodeBattle` |
