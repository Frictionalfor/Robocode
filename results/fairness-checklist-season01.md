# Fairness checklist — Season 1

- Engine version recorded, checksum verified: VERIFIED — audit-log.md M0 engine verification (Robocode 1.13.0 SHA-256 8c5ab5d8...)
- JDK version identical: VERIFIED — audit-log.md (OpenJDK 21.0.13.1)
- Common prompt identical across bundles: NOT VERIFIED — no diff output recorded
- Four workspaces from same baseline: VERIFIED — audit-log.md baseline commit e1a027b...
- Freeze time announced: VERIFIED — audit-log.md freeze entry 2026-12-05T21:45:00Z
- Commit/artifact hashes recorded: VERIFIED — audit-log.md freeze record
- Battle schedule matches results/schedule.json: VERIFIED — 300 rounds, verification report
- Every record has hashes/engine/JDK: VERIFIED — record sample S01-M1-A-R01
- Voided battles recorded: VERIFIED — 0 voids in 300 records
- Standings reproduced: VERIFIED — sha256 2fdb0a8c...
- Results published with audit log: VERIFIED — results/season-01/ committed
- No disqualification recorded: VERIFIED — audit-log.md organizer decision
