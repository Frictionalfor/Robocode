# Scoring

Status: **CONFIRMED (2026-12-05)**. The rules here are implemented in `arena/scoring/league.py` and tested with synthetic data. They must be confirmed by the organizer before the season.

## 1. Two separate scores

| Score | Purpose | Source |
|-------|---------|--------|
| Official Robocode score | Robocode's own per-round scoring | Engine output |
| League points | Tournament ranking | Win/draw/loss per matchup |

They are never added together.

## 2. Round outcome

A round is won by the robot that survives, or, if both survive or both are destroyed, by the engine's reported result. A round with no determinable winner is a **draw**. The engine's own outcome field is recorded as the source of truth.

## 3. Matchup outcome

A matchup contains 50 rounds (25 per orientation).

- Matchup **win** = more round wins than the opponent across the 50 rounds.
- Matchup **draw** = equal round wins.
- Matchup **loss** = fewer round wins.

## 4. League points

| Result | Points |
|--------|--------|
| Matchup win | 3 |
| Matchup draw | 1 |
| Matchup loss | 0 |

Each participant plays three matchups, so the maximum possible total is 9.

## 5. Statistics recorded per participant

- matchups won, drawn, lost
- rounds won, drawn, lost
- total official Robocode score
- total damage dealt
- total damage taken
- average survival time per round
- forfeits and voided battles (recorded separately; voided battles are excluded from totals)

## 6. Tie-breakers

Applied in order until one participant is separated:

1. Head-to-head league points between the tied participants.
2. Total official Robocode score.
3. Total damage dealt.
4. Total round wins.
5. Average survival time.

If still tied, the tied participants share the place. A documented playoff may be added by amendment; no playoff is defined in Season 1.

## 7. Ranking calculation

1. Compute league points for each participant.
2. Sort by league points, descending.
3. Within equal league points, apply the tie-breakers in section 6.
4. Assign places; equal participants share the place number (for example, 1, 1, 3).

## 8. Missing and invalid results

| Case | Treatment |
|------|-----------|
| Voided battle, rerun succeeds | Only the rerun counts |
| Voided battle, rerun fails | Escalated; the matchup is not scored until the organizer decides |
| Forfeit (robot failed to load) | The opponent wins the affected rounds; recorded as a forfeit |
| Missing record | Treated as void, never as a loss |

## 9. Limitations

- Official Robocode scores depend on the engine's scoring rules and are not normalized across battles.
- Round outcomes from a non-deterministic engine may not reproduce exactly.
- A 25-round sample per orientation is small. Statistical significance of ranking differences is not claimed.
