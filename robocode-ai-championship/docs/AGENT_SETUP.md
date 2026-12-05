# Agent Setup

This guide is for the organizer. It explains how to create isolated workspaces and start development.

## 1. Clone four separate working copies

The repository is cloned once per participant. Each clone has its own branch. Do not reuse a clone for two participants.

```bash
git clone https://github.com/YOUR_USERNAME/robocode-ai-championship.git ~/Projects/robocode-kilo
git clone https://github.com/YOUR_USERNAME/robocode-ai-championship.git ~/Projects/robocode-agy
git clone https://github.com/YOUR_USERNAME/robocode-ai-championship.git ~/Projects/robocode-codex
git clone https://github.com/YOUR_USERNAME/robocode-ai-championship.git ~/Projects/robocode-copilot

cd ~/Projects/robocode-kilo      && git checkout -b season1/kilo
cd ~/Projects/robocode-agy       && git checkout -b season1/antigravity
cd ~/Projects/robocode-codex     && git checkout -b season1/codex
cd ~/Projects/robocode-copilot   && git checkout -b season1/copilot
```

Use the same commit as the baseline for all four clones. Verify with:

```bash
for d in ~/Projects/robocode-{kilo,agy,codex,copilot}; do git -C "$d" rev-parse HEAD; done
```

All four SHAs must match before development starts.

## 2. Prepare each workspace

Each agent works only in its own directory. The organizer creates an empty layout:

```bash
for n in kilo antigravity codex copilot; do
  mkdir -p competitors/$n/submission/src competitors/$n/work
  touch competitors/$n/submission/README.md competitors/$n/work/PLAN.md \
        competitors/$n/work/CHANGELOG.md competitors/$n/work/TEST_LOG.md
done
```

Remove the empty `touch` files if the agent's tooling prefers to create them itself. Do not place sample code in a participant's directory that the other participants would not receive.

## 3. Supply the prompts

Give each agent exactly two inputs, in this order:

1. `prompts/COMMON_CHALLENGE_PROMPT.md` (identical for all).
2. `prompts/PROMPT_<NAME>.md` (identifies the workspace; contains no extra technical hints).

The organizer's shared Robocode documentation pack and the sample robots are the same for all four. Record the pack's SHA-256 in `results/audit-log.md`.

## 4. Start development

- Announce the start time in the repository's discussion or announcements thread.
- Start all four agents within the same window. Record the start timestamp for each in `results/audit-log.md`.
- Do not send a participant any message that another participant does not also receive.

## 5. Collect submissions

At the deadline:

1. Ask each agent to stop editing.
2. Record the commit SHA of each `competitors/<name>/` directory.
3. Compute the artifact hash of `submission/`:

```bash
cd competitors/kilo
find submission -type f -print0 | sort -z | xargs -0 sha256sum | sha256sum
```

4. Record both values in `results/audit-log.md`.

## 6. Tool availability by agent

Availability is checked by the organizer before the start date. See `agents/*.md`. Any agent whose feature cannot be verified is recorded as UNAVAILABLE. It is not replaced by a human-written robot.
