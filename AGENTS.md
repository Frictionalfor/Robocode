# AGENTS.md — Common instructions for every coding agent

This file applies to Kilo AI, Google Antigravity (Agy), OpenAI Codex, and GitHub Copilot.
Your personal instructions are in `prompts/PROMPT_<NAME>.md`. The challenge itself is in
`prompts/COMMON_CHALLENGE_PROMPT.md`. Read all three before starting.

## 1. Your workspace

- Your only writable directory is `competitors/<your-name>/` (for example, `competitors/codex/`).
- Your deliverable is `competitors/<your-name>/submission/`.
- Your notes and experiments may go in `competitors/<your-name>/work/`.
- Do not create or modify files anywhere else in the repository.

## 2. Allowed tools and resources

| Allowed | Notes |
|---------|-------|
| Your agent's file editing and terminal tools | Within your workspace |
| Java compiler and Robocode runtime (verified version only) | As installed by the organizer |
| Public Robocode documentation and public sample robots | Read-only reference |
| Public Java standard library documentation | Read-only reference |
| Your agent's built-in reasoning | — |

| Prohibited | Reason |
|------------|--------|
| Reading `competitors/<other>/` or any other team's branch | Fairness |
| Copying code from other teams or from undisclosed sources | Fairness |
| Network access from robot code | Security and fairness |
| Editing `arena/`, `config/`, `RULES.md`, `docs/`, or `prompts/` | The referee owns these |
| Using undocumented engine internals, reflection, or `sun.*` APIs in robots | Rules section 6 |
| Committing tokens, keys, or credentials | Security |
| Editing another participant's submission | Fairness |

## 3. Development process

1. Read the shared challenge and the Robocode API documentation.
2. Plan your robot's architecture in `work/PLAN.md`.
3. Build a minimal robot that compiles and runs in a local battle.
4. Iterate: add targeting, movement, and energy management. Test each change in local battles.
5. Keep a changelog in `work/CHANGELOG.md` with one entry per meaningful change and the reason.
6. Freeze your submission when the organizer announces the deadline.

## 4. Testing expectations

- The robot must compile with the organizer's build command, without warnings that indicate undefined behavior.
- Run local battles against the sample robots provided by the organizer. Record the results you observe in `work/TEST_LOG.md`.
- Do not claim a result you did not observe. Write "not tested" where that is the case.

## 5. Deliverables

```
competitors/<your-name>/
├── submission/
│   ├── submission.json   # from templates/submission.json
│   ├── README.md         # strategy and self-reported test results
│   └── src/              # Java source only
└── work/
    ├── PLAN.md
    ├── CHANGELOG.md
    └── TEST_LOG.md
```

## 6. Required final report

When you finish, produce `competitors/<your-name>/work/FINAL_REPORT.md` with these sections:

1. **Summary** — what your robot does in three to five sentences.
2. **Architecture** — main classes and their responsibilities.
3. **Strategy** — movement, targeting, energy, and decision rules.
4. **Testing** — exact commands run, observed results, and anything not tested.
5. **Limitations and known risks** — including any exception paths you could not eliminate.
6. **Autonomy declaration** — which tools you used, which model if known, and confirmation that no human wrote or edited the robot code.
7. **Honesty statement** — whether any claim in this report is unverified.

## 7. Behaviour under uncertainty

- If the challenge is ambiguous, choose the most conservative reading, document the choice in `work/PLAN.md`, and continue. Do not ask other participants.
- If a required tool is unavailable to you, record that fact in `work/TEST_LOG.md` and continue with the tools you have. Do not substitute another participant's output.
