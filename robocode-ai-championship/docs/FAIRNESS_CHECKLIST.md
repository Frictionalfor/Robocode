# Fairness Checklist

Tick each item and record the date and initials in `results/audit-log.md`.

## Before development

- [ ] Engine version recorded, checksum verified against the official source.
- [ ] JDK version chosen and recorded; identical for all participants.
- [ ] `prompts/COMMON_CHALLENGE_PROMPT.md` is identical across the four prompt bundles (verify with `diff`).
- [ ] Each `PROMPT_<NAME>.md` contains no technical hints absent from the common prompt.
- [ ] Four workspaces created from the same baseline commit.
- [ ] Development window and deadline announced to all participants at the same time.
- [ ] Each participant's feature availability confirmed; unavailable ones recorded as UNAVAILABLE.
- [ ] Documentation pack and sample robots identical for all participants.

## During development

- [ ] No participant has been given different information from another.
- [ ] No participant's workspace is accessible to another participant (separate clones, separate branches).
- [ ] Organizer has not edited any `competitors/` file.
- [ ] Any clarification is sent to all participants and logged as an amendment.
- [ ] Any reported violation has been investigated and recorded.

## Freeze

- [ ] Freeze time announced to all participants.
- [ ] Commit SHA recorded per participant.
- [ ] Artifact SHA-256 recorded per participant.
- [ ] Freeze occurred within the stated window for all four.

## Validation

- [ ] Each submission compiled with the organizer's build command.
- [ ] Static screening run and report archived.
- [ ] Flagged items reviewed and decisions recorded.
- [ ] Autonomy declarations present and consistent with the audit trail.

## Competition

- [ ] Battle schedule matches `results/schedule.json` (300 rounds).
- [ ] Every battle record has commit SHAs, hashes, engine version, and JDK version.
- [ ] Voided battles recorded, reruns applied per policy.

## After the competition

- [ ] Standings reproduced from raw records by a second run of the scoring code.
- [ ] Results published with the audit log.
- [ ] Any disqualification recorded with its evidence.
- [ ] Submissions published after the season closes, if permitted by the rules.
