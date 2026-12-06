# Roadmap

Status labels: **PLANNED**, **IMPLEMENTED**, **TESTED**, **VERIFIED**, **OFFICIAL**.
A milestone is OFFICIAL only after the organizer records it as complete in `results/audit-log.md`.

| Milestone | Goal | Status | Acceptance criteria |
|-----------|------|--------|---------------------|
| M0 | Environment and engine compatibility verification | PLANNED | Engine release, checksum, JDK, and Control API signatures recorded and verified |
| M1 | Sample robot and successful local battle | PLANNED | Sample compiles and runs a battle; output saved |
| M2 | Tournament runner using the verified Control API | PLANNED | Runs one battle from a spec and writes a valid battle record; runs under the isolation controls |
| M3 | Submission validator and result parser | TESTED | Unit tests pass; parser tested on real engine output (300 records, 6 matchups, 50 rounds each) |
| M4 | Agent workspace setup and fairness verification | TESTED | Four isolated workspaces created; fairness checklist: results/fairness-checklist-season01.md |
| M5 | Full Season 1 tournament | TESTED, VERIFIED | 300 records; hash check passed; standings reproduced (sha256 2fdb0a8c...); audit-log entry Season 1 official run |
| M6 | Dashboard and historical statistics | TESTED | Static page reads standings.json and matchups.json |
| M7 | Season 2 improvements | PLANNED | Lessons: early start; attribution bug in test records; exception counting limit; survival tracking; metadata file names |

## Dependencies

- M1 depends on M0.
- M2 depends on M1.
- M3 validator and scheduler have no engine dependency and can proceed in parallel.
- M4 depends on the frozen prompts and M0 for JDK selection.
- M5 depends on M2, M3, and M4.
- M6 depends on M5 output format, which is defined now.

## Acceptance criteria for Season 1 start

- Engine and JDK verified (M0).
- Local battle runs (M1).
- Runner works on one battle (M2).
- Validator and scheduler tests pass (M3).
- Four workspaces and identical prompts verified (M4).
- Rules and scoring confirmed by the organizer.
