# Season 1 Rules

Status: **PROPOSED — pending organizer sign-off before the season starts.**
Changes after the start require an amendment entry in section 14.

## 1. Purpose

Season 1 compares four autonomous AI coding agents by asking each to design,
implement, test, and improve a Java robot for Robocode Classic under identical
conditions.

## 2. Eligibility

A participant is eligible when:

1. It is one of the four named participants: Kilo AI, Google Antigravity (Agy), OpenAI Codex, GitHub Copilot.
2. It can access the identical shared challenge, documentation, JDK, and Robocode version listed in `config/season-01.json`.
3. Its feature (for example, a cloud agent mode) is confirmed available to the organizer before the start date. If it is not available, the participant is recorded as **UNAVAILABLE** and does not compete. It is not replaced by a human-written robot.

## 3. Fairness

All participants receive:

- the same challenge text (`prompts/COMMON_CHALLENGE_PROMPT.md`),
- the same Robocode version and checksum,
- the same JDK version,
- the same API documentation,
- the same development start time and deadline,
- the same development time budget,
- the same resource limits,
- the same tournament configuration.

The organizer may not give one participant additional hints, time, tooling, or corrections that are not given to all participants. Corrections to the shared challenge apply to everyone and are logged as amendments.

## 4. Autonomous development

- Each participant produces its robot by itself, using its own agent tooling.
- A human may operate the agent's interface (for example, pasting the prompt and starting a run). A human may **not** write, edit, debug, or refactor the robot's source.
- Manually assisted work is disqualified from the genuine ranking. It may be reported separately as an annotated, non-ranked entry, with the human's role described in full.
- Every submission declares its autonomy level in `submission.json` (see `templates/submission.json`).

## 5. Workspace restrictions

- Each participant works only in `competitors/<participant>/` on its own branch.
- A participant must not read another participant's workspace, branch, or private source during development.
- The competition engine, referee code, scoring rules, and tournament configuration are read-only for participants.
- Publicly available Robocode documentation and public sample robots may be used. Copying another participant's code, or code from any source that is not the public documentation or samples, is prohibited.

## 6. Robot restrictions

Robots must not:

- open network connections, or call external services,
- start or control external processes,
- use reflection, `sun.*` / `jdk.internal.*` APIs, or native code to escape the robot API,
- read or write files outside the robot's own data directory (if the engine provides one),
- read or write files in the competition or competitor workspaces,
- interfere with other robots, the engine, or the referee,
- use undocumented engine internals to inspect opponents' code or state,
- detect or manipulate the battle environment (for example, the random source or the timing) to gain advantage beyond what the public API provides.

Robocode's own sandbox is **not** a complete operating-system security boundary. The organizer enforces the restrictions above through static screening, process isolation, and review (see `docs/SECURITY.md`).

## 7. Submission requirements

Each submission is a directory `competitors/<participant>/submission/` containing:

- `submission.json` (metadata, see `templates/submission.json`),
- Java source for the robot(s) under `src/`,
- a `README.md` describing the robot strategy and test results in the participant's own words,
- no compiled `.class` or `.jar` files unless the organizer's build script generates them,
- no files larger than 1 MiB in total (configurable in `config/season-01.json`).

A submission must be frozen at the deadline by commit SHA and artifact hash (see `docs/TOURNAMENT_PROTOCOL.md`).

## 8. Tournament

The tournament format, battle schedule, and orientation rules are defined in `docs/TOURNAMENT_PROTOCOL.md` and `config/season-01.json`. Those files are authoritative when they conflict with prose.

## 9. Scoring

Scoring is defined in `docs/SCORING.md`. Official Robocode scores and league points are recorded separately.

## 10. Technical failures

- A battle that crashes because of the engine, the referee, or the infrastructure is **void** and is rerun under the rerun policy in `docs/TOURNAMENT_PROTOCOL.md`.
- A battle that crashes because of a robot's own error (exception, timeout, exceeding a resource limit) counts as a loss for that robot for that round, unless the rerun policy says otherwise.
- A robot that fails to compile is disqualified from the tournament and recorded with its build log. It may fix and resubmit only before the freeze deadline.

## 11. Disqualification

A participant is disqualified for:

1. Modifying another participant's workspace or submission.
2. Accessing another participant's private source during development.
3. Modifying the engine, referee, scoring, or configuration.
4. Using any prohibited technique listed in section 6.
5. Manipulating battle results or records.
6. Submitting a result that the organizer cannot reproduce from the frozen artifact, where the discrepancy is not explained by documented non-determinism.
7. Undisclosed human authorship of robot code.

Disqualification is recorded publicly with the evidence on which it was based.

## 12. Appeals and audit

- Any participant or observer may open an issue on the repository to raise a concern, labelled `audit`.
- The organizer responds in writing and records the decision in `results/audit-log.md`.
- The organizer must reveal the full artifact hashes, commit SHAs, tool and model information where available, and tournament configuration used for each result.
- An appeal of a disqualification must be decided by the organizer and reviewed by at least one independent maintainer if one is available. If none exists, this is stated publicly.

## 13. Publication

Battle records, standings, configuration, and the audit log are published in the repository. Source code of submitted robots is published after the season closes.

## 14. Amendments

| Date | Section | Change | Reason | Status |
|------|---------|--------|--------|--------|
| — | — | No amendments yet | — | — |
| 2026-12-06 | 13. Publication | Results are published: `results/season-01/` is committed; `results/raw/` and `results/logs/` stay local (gitignored). | Makes the publication rule explicit before results were published. | PROPOSED: pending organizer sign-off |
| 2026-12-06 | 3. Fairness | Early access incident: all four agents were given early access before the 00:30 IST start (kilo, antigravity and copilot had files before the start; codex had none). Decision: no disqualification; all four frozen submissions accepted; a restart was run at 01:15 IST. Evidence: `prestart-competitors-20261205T193146Z.tar.gz` (SHA-256 `a5e4d126…c46572`). | Organizer error; recorded for transparency, not as a rule change. | RECORDED: organizer decision |
