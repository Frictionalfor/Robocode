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

### Pre-start Robocode engine install removed from copilot workspace (2026-12-05T20:09:47Z)

| Item | Value |
|---|---|
| Path removed | `competitors/copilot/work/test-engine/` |
| File timestamp | 2026-12-05T18:09:37Z (23:39 IST, 5 Dec — before any announced start) |
| Confirmed in archive | Yes — `prestart-competitors-20261205T193146Z.tar.gz` (SHA-256: `a5e4d12682c4da924c4eac60d7453aa807b9e77bb60dc294a1c529ff23c46572`) |
| References in copilot files | None — `grep -rn "test-engine" competitors/copilot` returned no matches |
| Removed at (UTC) | 2026-12-05T20:09:47Z |
| Command | `rm -rf competitors/copilot/work/test-engine` |
| Verification | `find competitors/copilot -type d -name test-engine \| wc -l` → 0 |

**Origin question (open):** The `test-engine/` tree was timestamped 2026-12-05T18:09:37Z — 1h 35m before the restart start of 19:45 UTC, and before the workspace reset was performed. Its origin was not determined by this tooling. Two possibilities are recorded here for the organizer to resolve:

1. The copilot agent created it during the voided first attempt (before 18:59 UTC), in which case it was already captured in the evidence archive and correctly voided with the rest of that work.
2. Someone on the organizer side placed a Robocode install there as a setup convenience, in which case it is a setup error, not a competitor advantage.

The archive confirms the tree existed before the reset. The removal does not extend or change copilot's window. The organizer's ruling on this question determines how copilot's result is recorded in the final standings.

## Freeze — 2026-12-05T21:45:00Z (6 Dec 2026, 03:15 IST)

**Actor:** Organizer  
**Date (UTC):** 2026-12-05T21:45:00Z

No files were modified in any competitor folder after the freeze time (confirmed by `find competitors/$n -type f ! -name .gitkeep -newermt "2026-12-05 21:45:00 UTC"` returning empty for all four).

### Repo HEAD at freeze

`e1a027b62fe2827f4f983792d60def2c66bb5a3988f1b92145811e05f7eee17d`

### Frozen submission artifact hashes

Command per competitor (from `~/RoboCodeBattle`):
```
cd competitors/<name> && find submission -type f -print0 | sort -z | xargs -0 sha256sum | sha256sum
```

| Competitor | Code | Artifact SHA-256 |
|---|---|---|
| Kilo AI | KIL | `fff651c0627a68fd554991f284cd4e85bb1b4295f7a207151e5467c95e586322` |
| Google Antigravity (Agy) | AGY | `a5fd8f0a8fb1e69f6b0215a0349e2c4b77fdb434bd421ac6fe42f329b52c24cc` |
| OpenAI Codex | COD | `cac554db17763649eb029e80aeb448bb24135f2b29e3443392712c1b2b739329` |
| GitHub Copilot | COP | `0fff03f161acf81391f46fd11aec71c90bcbbd673125388adc1304fec09ebb33` |

### Agent stop times

Stop times are as reported by each agent's own session (self-reported; not independently verified by a tool):

| Competitor | Reported stop time (UTC) | Note |
|---|---|---|
| Kilo AI | before freeze | last file 2026-12-06T01:19:08Z IST = 19:49 UTC |
| Google Antigravity | before freeze | last file 2026-12-06T01:20:02Z IST = 19:50 UTC |
| OpenAI Codex | before freeze | last file 2026-12-06T01:36:59Z IST = 20:06 UTC |
| GitHub Copilot | before freeze | last file 2026-12-06T01:17:38Z IST = 19:47 UTC |

All four stopped well before the freeze at 21:45 UTC. Stop times are derived from filesystem mtime of the last-modified file; no agent explicitly logged a stop timestamp.

## Viewing battle (2026-12-06)

**Actor:** Organizer  
**Date (IST):** 2026-12-06

### Early-start facts

The original season start was announced as 2026-12-05T19:00:00Z (00:30 IST, 6 Dec). File
timestamp analysis of the first attempt (before the workspace reset) showed that three
competitors had files predating that start. The pre-reset workspace is preserved in
`/home/frictional/season1-evidence/prestart-competitors-20261205T193146Z.tar.gz`.
Earliest file per competitor in that archive:

| Competitor | Earliest timestamp (from archive / pre-reset) | Note |
|---|---|---|
| Kilo AI | 2026-12-06T00:22:00+05:30 (00:22 IST, 6 Dec) | Before original 00:30 IST start |
| Google Antigravity | 2026-12-06T00:22:00+05:30 (00:22 IST, 6 Dec) | Before original 00:30 IST start |
| OpenAI Codex | — | No files before 01:15 IST restart start |
| GitHub Copilot | 2026-12-05T23:39:00+05:30 (23:39 IST, 5 Dec) | Before any announced start (includes test-engine install) |

The season was restarted at 2026-12-05T19:45:00Z (01:15 IST). All competitor workspaces
were wiped and scaffolded fresh. The current workspace contains only files written after
the restart start. Earliest file in the current (post-reset) workspace per competitor:

| Competitor | Earliest current file | Timestamp (UTC) |
|---|---|---|
| Kilo AI | `submission/src/kilo/KiloRobot.java` | 2026-12-06T01:15:21Z IST = 19:46 UTC |
| Google Antigravity | `work/PLAN.md` | 2026-12-06T01:15:24Z IST = 19:45 UTC |
| OpenAI Codex | `work/PLAN.md` | 2026-12-06T01:16:46Z IST = 19:46 UTC |
| GitHub Copilot | `submission/README.md` | 2026-12-06T01:15:42Z IST = 19:45 UTC |

All current files postdate the restart start. No post-freeze modifications were found
(`find competitors/$n -type f ! -name .gitkeep -newermt "2026-12-05 21:45:00 UTC"` returned
empty for all four).

### Organizer decision

No disqualification. All four submissions accepted as frozen at 2026-12-05T21:45:00Z
(03:15 IST). No post-freeze changes to competitors/. The pre-restart work is void and
excluded from Season 1 results; it is preserved in the evidence archive for the record.

### Freeze record note

The freeze entry was written at approximately 2026-12-06T04:13 IST (09:43 IST — written
after the session resumed), for the freeze time of 03:15 IST. The artifact hashes were
computed from the workspace state at that time. Timestamp check after the 21:45 UTC
freeze showed no changes under competitors/. Hashes were taken later; they describe
folder contents at hash time.

### VIEWING BATTLE — not an official result

A single viewing battle was run between two competitors for demonstration purposes.
See details below.

### Viewing battle details

**VIEWING BATTLE — not an official result**

| Item | Value |
|---|---|
| Date (UTC) | 2026-12-06 (post-freeze) |
| Matchup | `kilo.KiloRobot` vs `codex.OrbitSentinel` |
| Rounds | 5 |
| Battlefield | 800×600 |
| Robocode home | `/home/frictional/viewing-battle` (separate copy; shared install not modified) |
| Robot sources | Frozen copies compiled from `/tmp/vb-src/` scratch; competitors/ not modified |
| Log path | `/home/frictional/viewing-battle/battle.log` |
| Display | Headless (`visible=false`); `visible=true` attempted but failed with `HeadlessException` — no display server available in this session |
| Robot filter | `"kilo.KiloRobot*,codex.OrbitSentinel*"` — the `*` suffix is required by `RobocodeEngine.getLocalRepository()` to match unversioned robots |

**battle.log (full output):**
```
BATTLE COMPLETED
  rank 1: codex.OrbitSentinel*                  score=752  firsts=5
  rank 2: kilo.KiloRobot*                       score=244  firsts=0
VIEWING BATTLE COMPLETE — not an official result
```

**VIEWING BATTLE — not an official result.** This is a single 5-round demonstration
run; not part of the Season 1 tournament standings.

### Visible battle run (organizer desktop, 2026-12-06)

Run by the organizer on the Arch desktop (`DISPLAY=:1`, `WAYLAND_DISPLAY=wayland-1`).
`RunViewingBattle` with `visible=true`, no `-Djava.awt.headless=true` flag.

Command:
```
export VB=~/viewing-battle
cd "$VB"
java -cp "$VB/libs/*:$VB" RunViewingBattle "$VB" | tee "$VB/battle-visible.log"
```

**battle-visible.log (full output, pasted by organizer):**
```
BATTLE COMPLETED
  rank 1: codex.OrbitSentinel*                  score=712  firsts=4
  rank 2: kilo.KiloRobot*                       score=334  firsts=1
VIEWING BATTLE COMPLETE — not an official result
```

**VIEWING BATTLE — not an official result.** `codex.OrbitSentinel` won 4 of 5 rounds
(score 712). `kilo.KiloRobot` won 1 of 5 rounds (score 334).

### Review report

Final review completed 2026-12-06. Reports written to `~/season1-review/` (outside repo):
`kilo.md`, `antigravity.md`, `codex.md`, `copilot.md`, `SUMMARY.md`.

### M2 runner — organizer additions to the runner home (2026-12-06)

The tournament runner home (`/home/frictional/tournament-runner`) is a separate copy of
the shared Robocode install. Competitor code never enters the shared install. The
following files were added by the organizer to the runner home only, to satisfy the
Robocode `<ClassName>.properties` convention; none are part of any frozen submission:

| Source (read from competitors/, read-only) | Placed in runner home as | Reason |
|---|---|---|
| `competitors/kilo/submission/src/kilo/robot.properties` | `robots/kilo/KiloRobot.properties` | Renamed to match the class-name convention (was `robot.properties`) |
| `competitors/antigravity/submission/src/ag/robo/AegisPrime.properties` | `robots/ag/robo/AegisPrime.properties` | Already correctly named |
| `competitors/codex/work/build/robots/codex/OrbitSentinel.properties` | `robots/codex/OrbitSentinel.properties` | Missing from codex's `submission/src/` (noted in review); taken from its build artifact |
| `competitors/copilot/submission/CopilotPulse.properties` | `robots/CopilotPulse.properties` | Located at submission root rather than `src/` (noted in review) |

Robot sources are compiled from scratch copies under `/tmp`, never from inside
`competitors/`. Frozen artifact hashes are verified against this log before every run;
all four matched on each invocation.

### M2 test battle (2026-12-06)

`S01-M1-A-R01` re-run with `--classification test`. Per-robot survival tracking now
records each robot's last non-DEAD turn (from `TurnEndedEvent` snapshots:
`ITurnSnapshot.getRobots()` → `IRobotSnapshot.getState()` against `RobotState.DEAD`).
Damage is recorded as four separate engine-reported terms per robot
(`getBulletDamage`, `getBulletDamageBonus`, `getRamDamage`, `getRamDamageBonus` from
`robocode.BattleResults`, per the Javadoc embedded in `robocode-1.13.0-setup.jar`),
with `damage_dealt` = bullet damage + ram damage (kill bonuses excluded and recorded
separately). Engine-reported robot names and versions are captured from
`RobotSpecification.getName()` / `getVersion()`.

Record: `results/raw/S01-M1-A-R01.json`, classification "test". Unit tests: 67 pass.

## M2 test records — corrections (2026-12-06)

- 2026-12-06 | Attribution bug in early test records: name matching failed for ag.robo.AegisPrime 1.0*, winner stats were assigned to the wrong robot; fixed by using getIndexedResults() | Kilo (organizer) | S01-M1-A-R01 re-run
- 2026-12-06 | Exception-count limitation: robot_exceptions set to null with note "not measured: robots may catch and discard exceptions silently"; console-based count retained as stack_traces_seen | Kilo (organizer) | run_battles.py / S01-M1-A-R01.json
- 2026-12-06 | 150-turn post-win continuation observed; mechanism unverified; no docs reference found | Kilo (organizer) | observed in test run

## Season 1 official run (2026-12-06)
- Start (UTC): 2026-12-06T08:17:22Z; IST: 2026-12-06T13:47:22+05:30
- End (UTC): 2026-12-06T08:45:00Z; IST: 2026-12-06T14:15:00+05:30
- Total battles: 300; voids: 0; reruns: 0
- Hash check result: passed (verify_hashes)
- Standings SHA-256: 2fdb0a8c537940fcb73b4a137311ebbc624312cede5de872a1ac2ce43d3c97eb
