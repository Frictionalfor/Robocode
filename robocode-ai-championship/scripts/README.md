# Scripts

| Script | Purpose | Status |
|--------|---------|--------|
| `validate_json.py` | Checks that every JSON file parses and that the season configuration contains required keys | IMPLEMENTED |
| `check_docs.py` | Checks required documents exist and relative Markdown links resolve | IMPLEMENTED |

Run both from the repository root:

```bash
python3 scripts/validate_json.py
python3 scripts/check_docs.py
```

Git and freeze scripts (commit SHA and artifact hash recording) are described in `docs/AGENT_SETUP.md` and are not yet automated.
