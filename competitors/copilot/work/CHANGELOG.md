# Changelog

- Initial implementation: created `CopilotPulse` with radar locking, linear prediction, distance-based fire power, wall-aware strafing, and hit recovery.
- Metadata: added submission JSON, README, and Robocode properties.
- Battle setup: switched to the default-package layout after the Robocode repository mis-prefixed a package directory during isolated loading.
- Testing: compiled successfully; observed 10-round wins against SittingDuck, RamFire, and Walls, and a 9-1 win against Corners.
