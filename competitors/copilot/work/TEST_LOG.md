# Test Log

# Test Log

## Environment

- Java: OpenJDK 21.0.13.1
- JDK: `javac 21.0.13.1`
- Robocode: 1.13.0
- Battlefield: 800 x 600

## Commands and observed results

Compilation and static validation:

```bash
javac -cp '/home/frictional/robocode-1.13.0/libs/*' -d competitors/copilot/work/build/robots $(find competitors/copilot/submission/src -name '*.java')
python3 arena/validator/validate_submission.py competitors/copilot/submission --json
```

Result: compilation succeeded. The validator reported `pass`, 0 blocking findings, and 0 review findings.

Local 10-round battles:

```text
RunCopilotPulse ... sample.SittingDuck
CopilotPulse 10 firsts, score 1801
SittingDuck 0 firsts, score 0

RunCopilotPulse ... sample.Corners
CopilotPulse 9 firsts, score 1662
Corners 1 first, score 242

RunCopilotPulse ... sample.RamFire
CopilotPulse 10 firsts, score 1954
RamFire 0 firsts, score 359

RunCopilotPulse ... sample.Walls
CopilotPulse 10 firsts, score 1759
Walls 0 firsts, score 66
```

Not tested: the full Season 1 participant round robin or 25-round-per-orientation matchups. The organizer's tournament runner was not present in this baseline.
