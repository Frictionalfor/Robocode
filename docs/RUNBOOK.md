# Runbook (organizer)

## 1. Environment verification

```bash
java -version           # must match the verified JDK in config/season-01.json
javac -version
python3 --version       # 3.10+
git --version
```

Check the engine checksum once it is obtained:

```bash
sha256sum robocode-<version>-setup.jar   # file name depends on the official release
```

Compare with the value in `config/season-01.json` and `results/audit-log.md`.

## 2. Repository checks

```bash
python3 scripts/validate_json.py
python3 -m unittest discover -s arena/tests -t . -v
python3 arena/controller/schedule.py --config config/season-01.json --out results/schedule.json
```

## 3. Build

Build command for robots (planned in M2; the exact command depends on the engine layout):

```bash
javac -cp "$ROBOCODE_HOME/libs/*" -d build/robots $(find competitors/<name>/submission/src -name '*.java')
```

`ROBOCODE_HOME` must be set by the organizer. It is not defined in the repository.

## 4. Validation

```bash
python3 arena/validator/validate_submission.py competitors/<name>/submission --json
```

Exit code `0` means no blocking findings. Exit code `1` means blocking findings; read the report. Exit code `2` means a usage or I/O error.

## 5. Battle execution (planned, M2)

Not available yet. The runner will read `results/schedule.json`, execute each battle spec, and write one record per battle to `results/raw/`.

## 6. Result generation (planned)

Scoring code reads the battle records and writes `results/standings.json` and `results/standings.csv`.

## 7. Troubleshooting

| Symptom | Likely cause | Action |
|---------|--------------|--------|
| `javac` version mismatch | Wrong JDK selected | Check `JAVA_HOME`, use the verified JDK |
| Validator flags a file | Heuristic false positive | Review manually; record the decision |
| Schedule has fewer than 300 rounds | Config changed | Compare with `config/season-01.json`; restore or amend |
| Checksum mismatch on engine | Corrupted or different download | Re-download from the official source; do not proceed |
| JSON validation fails | Syntax error | Run `scripts/validate_json.py` for the file and line |

## 8. Publishing

1. Freeze submissions and record hashes.
2. Run the tournament and archive the raw records.
3. Generate standings and statistics.
4. Commit results with a tag such as `season-01-results`.
5. Update the README status table.
