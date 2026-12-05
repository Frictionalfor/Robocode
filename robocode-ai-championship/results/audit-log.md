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
| `sha256sum /tmp/robocode-1.13.0-setup.jar` | `8c5ab5d808c4b71a07f6a9f9a708bf8ea79e43b4f11e3470590b6d6bb5826e01` |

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
