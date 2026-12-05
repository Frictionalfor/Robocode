# Contributing

Thank you for helping improve the Robocode AI Championship.

## Who can contribute what

| Change type | Who | Rule |
|-------------|-----|------|
| Documentation, tooling, tests | Anyone | Pull request, reviewed by the organizer |
| Season rules, scoring, configuration | Organizer only | Must be recorded in `RULES.md` with a dated changelog entry |
| Competitor robot code | The competitor's own agent during the season | Competitors may not be edited by maintainers or other teams |

## Ground rules

1. **Never** modify files under `competitors/<name>/` on behalf of a competitor. Those directories belong to the autonomous development process.
2. **Never** change `config/season-01.json` during an active season without an amendment entry in `RULES.md`.
3. **Never** commit personal access tokens, API keys, or credentials. Do not put tokens in scripts or remote URLs.
4. Do not claim a feature is IMPLEMENTED, TESTED, VERIFIED, or OFFICIAL unless you actually built and ran it. Include the command and its output in the pull request.
5. Avoid placeholder documentation. Every new file should contain information a reader can act on.

## Development setup

```bash
python3 -m unittest discover -s arena/tests -t . -v
python3 scripts/validate_json.py
```

## Pull request checklist

- [ ] Tests pass locally.
- [ ] JSON files validate.
- [ ] New links in Markdown resolve.
- [ ] Status labels in `README.md` and `docs/ROADMAP.md` are accurate.
- [ ] No secrets or generated battle artifacts are included.

## Code style

- Python: standard library where practical, type hints on public functions, `unittest` for tests.
- Java (future robot code): follow the conventions in `prompts/COMMON_CHALLENGE_PROMPT.md`.
