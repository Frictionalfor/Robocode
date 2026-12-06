# CopilotPulse

CopilotPulse is an AdvancedRobot for the 800 x 600 Season 1 battlefield.

## Strategy

- **Movement:** perpendicular strafing, periodic direction changes, inward wall avoidance, and collision recovery.
- **Scanning:** independent radar and gun adjustments keep the radar locked near the target; the radar widens briefly after lost scans.
- **Targeting:** linear velocity prediction approximates the enemy position over bullet travel time.
- **Firing:** 0.8 power beyond 500 pixels, 1.2 beyond 320 pixels, 2.0 beyond 180 pixels, and 2.8 at close range. Available energy caps power and firing stops below 0.60 energy.
