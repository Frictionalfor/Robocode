# Army Tank Roster — Created by Swanand (`Frictionalfor`)

This document indexes all custom Classic Robocode tanks, coordinated `.team` formations,
and battle presets created by **Swanand (`Frictionalfor`)** in [`army/`](../army/README.md).

## Directory Layout

```text
army/
├── build.sh                  # Compiles all Java bots, runs CoreMathTest, deploys to Flatpak Robocode
├── README.md                 # Army quick-start guide
├── battles/                  # Ready-to-run .battle presets
└── src/army/
    ├── core/                 # Shared engine: GeoMath, TargetingEngine, HudPainter, ArmyBotBase
    ├── corps/                # Combined-arms 5-role army + ArmyCorps.team
    ├── crazy/                # 5 chaotic/experimental tanks
    ├── duel/                 # 3 elite duelists (Wave Surfing, Pattern Matching, Anti-Gravity)
    ├── squad/                # Radio squad + 120-energy AssaultDroid + DroidPlatoon/SpecOpsStrike teams
    ├── war/                  # Shared Sniper, Rusher, Heavy, Bomber role engines
    ├── teama/ & teamb/       # Symmetric 5v5 Blue (TeamA) vs Red (TeamB) with zero-friendly-fire guard
    ├── boss/                 # 3-Phase 1v5 Raid Boss (BigBull) vs 5-tank HunterPack team
    ├── formation/            # PhalanxSquad (shield wall) vs PincerSquad (flanking wings)
    ├── vip/                  # Protect-the-VIP (EscortTeam) vs AssassinTeam
    ├── evo/                  # Persistent self-evolving EvoTank (saves genes via getDataFile)
    ├── prime/                # SwanandPrime k-NN Dynamic Clustering + Multi-Wave Surfing duelist
    ├── gene/                 # SwanandGeneBot 10-gene DNA tank (bred by scripts/breed_bot.c)
    ├── special/              # 6 specialist archetypes (MirageDodger, MirrorPhantom, BulletShielder, etc.)
    ├── tactical/             # Tactical pack (GhostWalker, OrbitalArtillery, MagneticSpinner, VortexCharger)
    ├── cyber/                # Cyber pack (PulseSniper, EchoTracker, ShadowDecoy, OverdriveBruiser)
    ├── legends/              # Melee legends pack (HydraHead, TitanAnchor, LightningFlanker, NovaChaos)
    └── test/                 # Standalone CoreMathTest verification suite
```

## Accessing & Running Swanand's Robots

1. **Build and deploy** into your local Classic Robocode / Flatpak Robocode (`org.robocode.Robocode`):
   ```bash
   cd army
   ./build.sh --deploy
   ```
2. **Launch Robocode** (`flatpak run org.robocode.Robocode`) and open any preset in **Battle → Open**:
   - `team_a_vs_team_b.battle` — 5v5 Blue vs Red (1 Sniper, 2 Rushers, 1 Heavy, 1 Bomber per side, zero friendly fire)
   - `boss_big_bull.battle` — 1v5 3-Phase Raid Boss `BigBull` vs `HunterPack`
   - `phalanx_vs_pincer.battle` — Formation warfare (`PhalanxSquad` vs `PincerSquad`)
   - `vip_assassination.battle` — Protect the VIP (`EscortTeam` vs `AssassinTeam`)
   - `evo_duel.battle` — Persistent learning `EvoTank` arena
   - `specialists_showcase.battle` — 6-way specialist archetype showcase
   - `army_warfare.battle` — 15-bot army Free-For-All
   - `squad_clash.battle` — 3-team (`DroidPlatoon`, `ArmyCorps`, `SpecOpsStrike`) tactical war

See [README.md](../README.md) for the Season 1 AI Championship overview.
