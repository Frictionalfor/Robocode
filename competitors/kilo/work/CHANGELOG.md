# Changelog — Kilo AI

M1 — Plan written in work/PLAN.md.
  Reason: Document architecture, constraints, and milestones before coding (AGENTS.md section 3).

M2 — Minimal robot compiles and runs one local battle.
  Reason: Verify the build command and Control API battle harness work.
  Change: Created kilo/KiloRobot.java (move/scan/fire skeleton), robot.properties, submission.json. Compiles cleanly with javac against robocode-1.13.0 libs. Beat sample.SittingDuck 25/0 in a local Control API battle.

M3 — Movement and scanning implemented and tested.
  Reason: Avoid being an easy target and track opponents.
  Change: Orbital (tangential) movement around the target with wall avoidance and periodic orbit-direction reversal; radar lock-on; target tracking (bearing, distance, heading, velocity, energy, last-seen position). Tested vs sample.SittingDuck, sample.TrackFire, sample.Walls, sample.SpinBot, sample.Fire, sample.Crazy, sample.RamFire, sample.Target, sample.VelociRobot, sample.MyFirstRobot, sample.Corners — Kilo won all 11 matchups, 0 battle errors.

M4 — Targeting and firing implemented and tested.
  Reason: Fire with a justifiable targeting strategy.
  Change: Linear targeting with bullet-travel-time prediction (bullet speed = 20 - 3*power), gun turned to predicted intercept point, radar kept locked. Fires when gun aligned within 5 degrees and gun heat is 0.

M5 — Energy management and edge-case handling.
  Reason: Manage energy consciously; behave sensibly when damaged or unseen.
  Change: chooseFirePower() — max power (3) against stationary targets and at close range, power 2 at mid range, power 1 at long range, no fire when energy <= 1.0; fire capped at energy - 0.1. onHitByBullet/onHitRobot/onHitWall dodge responses. Full run() loop wrapped in try/catch with a defensive fallback so an unhandled exception cannot end the round. When the target is unseen for >8 ticks, the robot hunts (spins radar/gun).

M6 — Final testing against public sample robots recorded in work/TEST_LOG.md.
  Reason: Meet testing expectations; honest reporting.
  Change: Ran 11 Control API battles (25 rounds each) vs all public sample robots; Kilo won every battle, 0 errors.

M7 — Final report written; submission frozen.
  Reason: Complete deliverables.
  Change: submission.json, README.md finalized; work/FINAL_REPORT.md written; validator run (pass).
