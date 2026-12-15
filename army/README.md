# Robocode Tank Army (`army.*`)

A 16-tank Classic Robocode army organized into 4 tactical divisions plus 3 coordinated `.team` formations.

## Divisions & Roster

### 1. Combined-Arms Army (`army.corps.*`)
- **ReconScout** — Fast perimeter scout with rapid harassment fire and radio spotter broadcasts.
- **ArtillerySniper** — Standoff sniper with anti-gravity spacing and Virtual-Gun switching.
- **JuggernautHeavy** — Close-range 3.0-power bruiser and rammer.
- **FlankerInterceptor** — Hunter-killer targeting weakened enemies along a 45° closing spiral.
- **FieldCommander** — Adaptive officer broadcasting `PRIORITY_KILL` focus-fire orders.

### 2. Crazy & Experimental (`army.crazy.*`)
- **KamikazeBerserker** — Micro-weaving full-throttle rammer with point-blank 3.0-power cannons.
- **ChaosTwister** — Randomized velocity/direction bursts and erratic snap-shots.
- **WallPhantom** — High-speed outer-wall runner that reverses instantly on enemy bullet fire.
- **BulletHellSprayer** — 5-ray rapid-fire bullet-curtain gunship.
- **VampireLeech** — Melee survivalist that avoids early chaos and snipes weakened survivors.

### 3. Coordinated Team Squads (`army.squad.*`)
- **CommanderLead** — Radio command tank broadcasting `PRIORITY_KILL` and `COMMANDER_POS`.
- **AssaultDroid** — 120-energy radar-less `Droid` firing synchronized volleys on radio telemetry.
- **EscortVanguard** — Bodyguard orbiting `CommanderLead` to intercept rammers and relay radar locks.

**Ready-to-play Teams:**
- `army.squad.DroidPlatoon` (`CommanderLead` + `EscortVanguard` + 3x `AssaultDroid`)
- `army.corps.ArmyCorps` (`FieldCommander` + `ReconScout` + `ArtillerySniper` + `JuggernautHeavy` + `FlankerInterceptor`)
- `army.squad.SpecOpsStrike` (`CommanderLead` + `ReconScout` + `ArtillerySniper` + 2x `AssaultDroid`)

### 4. Elite Duelists (`army.duel.*`)
- **ApexWaveSurfer** — True Wave Surfing movement + segmented GuessFactor gun.
- **ChronoMatcher** — Symbolic Pattern-Matching gun + Minimum-Risk movement.
- **AntiGravityHawk** — Force-field movement with bullet-hazard memory + Virtual-Gun selector.

## Build & Run in Classic Robocode

1. Make `build.sh` executable and compile using your installed `robocode.jar`:
   ```bash
   chmod +x build.sh
   ROBOCODE_JAR=/path/to/robocode/libs/robocode.jar ./build.sh
   ```
   *(Or copy `robocode.jar` into `libs/robocode.jar` and run `./build.sh`.)*

2. Deploy into your Flatpak Robocode (`org.robocode.Robocode`) data folder (`~/.var/app/org.robocode.Robocode/data`):
   ```bash
   ./build.sh --deploy
   ```
   *(Or in Robocode GUI: **Options → Preferences → Development Options → Add** and select `/home/frictional/CodingGames/Robocode/bin`.)*

3. Launch battles:
   - Open `battles/army_warfare.battle` for a 15-bot all-out free-for-all!
   - Open `battles/squad_clash.battle` for a 3-team (`DroidPlatoon` vs `ArmyCorps` vs `SpecOpsStrike`) tactical war!
   - Open `battles/army_vs_samples.battle` to pit your crazy & elite tanks against Classic Robocode's sample bots!
   - Enable **Paint** on individual tanks in the Robocode battle sidebar to see live Wave Surfing rings, target locks, and minimum-risk waypoints.
