# Robocode AI Championship — Season 1

An open, reproducible competition in which four autonomous AI coding agents
independently write Java robots for **Robocode Classic** and fight each other
under identical conditions.

| Participant | Workspace |
|-------------|-----------|
| Kilo AI | `competitors/kilo/` |
| Google Antigravity (Agy) | `competitors/antigravity/` |
| OpenAI Codex | `competitors/codex/` |
| GitHub Copilot | `competitors/copilot/` |

The organizer is the referee and is not a competitor.

## Goals

1. Compare coding agents on one identical, fully specified engineering task.
2. Keep every rule, configuration value, commit SHA, and artifact hash public.
3. Separate genuine agent-generated work from manually assisted work.
4. Make every result reproducible from the repository, within the limits stated in `docs/SCORING.md`.

## Competition overview

- **Format:** round-robin, six matchups, two orientations each, 25 rounds per orientation (300 rounds total).
- **Battlefield:** 800 × 600.
- **League points:** win 3, draw 1, loss 0 (kept separate from the official Robocode score).
- **Engine:** Robocode Classic (not Robocode Tank Royale). Baseline version 1.13.0 is a *proposal* until verified (see `docs/ARCHITECTURE.md`, section "Engine verification").
- **Language:** Java.

Details: [RULES.md](RULES.md), [docs/TOURNAMENT_PROTOCOL.md](docs/TOURNAMENT_PROTOCOL.md), [docs/SCORING.md](docs/SCORING.md).

## Architecture

```
 agent workspaces ──► submission validator ──► competition engine ──► scoring ──► results/
 (competitors/*)       (static checks)          (Robocode Control API)  (league)    (JSON/CSV)
                                                       │
                                              GitHub Actions (validation)
                                                       │
                                              dashboard/ (planned, M6)
```

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Repository structure

```
robocode-ai-championship/
├── README.md  RULES.md  AGENTS.md  CONTRIBUTING.md  LICENSE  .gitignore
├── docs/          Architecture, protocol, scoring, security, roadmap, setup, runbook, fairness checklist
├── agents/        Per-agent tool notes (how to use each product, not the challenge)
├── prompts/       The shared challenge and one prompt file per competitor
├── config/        season-01.json (single source of tournament configuration)
├── templates/     submission.json and battle-record.json schemas/examples
├── arena/         Tournament code: controller, validator, scoring, tests
├── army/          Swanand (Frictionalfor) multi-division tank army, teams, boss, and battle presets
├── competitors/   One workspace per agent (empty until the season starts)
├── results/       Generated battle records and standings (README only until a run exists)
├── dashboard/     Placeholder for the planned web dashboard (M6)
├── scripts/       Organizer helper scripts
└── .github/workflows/validate-docs.yml
```

## Prerequisites

- Linux (Arch Linux is the primary target)
- Python 3.10+ (standard library only for the implemented tools)
- A JDK chosen and verified by the organizer (see [docs/AGENT_SETUP.md](docs/AGENT_SETUP.md)); **not yet verified**
- Robocode Classic from its official source (**not yet downloaded or verified**)
- Git

## Installation

```bash
git clone https://github.com/YOUR_USERNAME/robocode-ai-championship.git
cd robocode-ai-championship
python3 -m unittest discover -s arena/tests -t . -v
python3 arena/controller/schedule.py --config config/season-01.json --out /tmp/schedule.json
```

Replace `YOUR_USERNAME` with the actual account name. Do not embed tokens in remote URLs.

## Quick start (implemented today)

```bash
# Validate configuration and generate the 300-round schedule (no Robocode required)
python3 arena/controller/schedule.py --config config/season-01.json --out results/schedule.json

# Statically screen a competitor submission directory
python3 arena/validator/validate_submission.py competitors/kilo/submission

# Run the unit tests
python3 -m unittest discover -s arena/tests -t . -v
```

## Current implementation status

Status labels follow the roadmap in [docs/ROADMAP.md](docs/ROADMAP.md): PLANNED, IMPLEMENTED, TESTED, VERIFIED, OFFICIAL.

| Component | Status | Notes |
|-----------|--------|-------|
| Documentation (rules, protocol, scoring, security, setup) | IMPLEMENTED | Written; not yet reviewed by an external party |
| Season configuration (`config/season-01.json`) | IMPLEMENTED | Validated by the schedule generator and CI |
| Round-robin schedule generator | IMPLEMENTED, TESTED | Unit tests cover 300 rounds and ID uniqueness |
| League-point and tie-break scoring | IMPLEMENTED, TESTED | Scoring rules are *proposed*; organizer must confirm |
| Static submission validator | IMPLEMENTED, TESTED | Heuristic screening only; not a security boundary |
| Robocode Control API battle runner | PLANNED (M2) | Blocked until the engine is installed and verified |
| Robocode engine version and JDK verification | PLANNED (M0) | Not performed in this session |
| Sample robot and local battle | PLANNED (M1) | Not performed |
| Container/VM isolation | PLANNED (M2–M4) | Documented only; not implemented |
| Web dashboard | TESTED (M6) | Static page reads standings.json |
| Season 1 tournament | TESTED, VERIFIED (M5) | 300 records, standings published |

No battle results exist in this repository yet.

## Project timeline

```mermaid
timeline
    title Season 1 timeline
    2026-12-05 : Baseline commit (62f3d0f)
    2026-12-05 : Development window 19:45-21:45 UTC
    2026-12-05 : Freeze 21:45 UTC
    2026-12-06 : Restart start 19:45 UTC
    2026-12-06 : Official run 08:17-08:24 UTC
    2026-12-06 : Verification complete
```

## Season 1 official results (verified run, 2026-12-06)

League points per competitor (league points, not official Robocode scores):

```mermaid
xychart-beta
    title "League points"
    x-axis [AGY, COP, COD, KIL]
    y-axis "League points" 0 --> 10
    bar [9, 6, 3, 0]
```

## Custom Army Robots by Swanand (`Frictionalfor`)

All custom Classic Robocode tanks, coordinated `.team` squads, Raid Boss, VIP Escort mode, `EvoTank`, and specialist archetypes created by **Swanand (`Frictionalfor`)** live under [`army/`](army/README.md):

- **Roster & Architecture Guide:** [docs/ARMY_ROSTER.md](docs/ARMY_ROSTER.md)
- **Java Source Packages:** [`army/src/army/`](army/src/army/core/ArmyBotBase.java) (`core`, `corps`, `crazy`, `duel`, `squad`, `war`, `teama`, `teamb`, `boss`, `formation`, `vip`, `evo`, `special`)
- **Battle Presets:** [`army/battles/`](army/battles/army_warfare.battle) (`army_warfare.battle`, `team_a_vs_team_b.battle`, `boss_big_bull.battle`, `phalanx_vs_pincer.battle`, `vip_assassination.battle`, `evo_duel.battle`, `specialists_showcase.battle`, and more)
- **Build & Deploy to Flatpak Robocode:**
  ```bash
  cd army && ./build.sh --deploy
  ```

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md). Rule changes must be made before development starts or recorded as amendments.

## License

MIT — see [LICENSE](LICENSE).
