# Arena

Organizer-owned tournament code. Competitors must not modify this directory.

| Path | Purpose | Status |
|------|---------|--------|
| `controller/schedule.py` | Builds the 300-round schedule from `config/season-01.json` | IMPLEMENTED, TESTED |
| `controller/` (runner) | Robocode Control API battle runner | PLANNED (M2) |
| `validator/validate_submission.py` | Static screening of submissions (heuristic) | IMPLEMENTED, TESTED |
| `scoring/league.py` | League points, tie-breaks, standings | IMPLEMENTED, TESTED |
| `tests/` | `unittest` suites for schedule, validator, and scoring | IMPLEMENTED |
| `scripts/` | Organizer helper scripts (reserved) | PLANNED |

## Run the tests

```bash
python3 -m unittest discover -s arena/tests -t . -v
```

No Robocode installation is required for these tests. They use synthetic battle records only.
