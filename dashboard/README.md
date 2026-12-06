# Dashboard (M6)

Static page. Run `python3 -m http.server 8000` from repo root, open http://localhost:8000/dashboard/.

Data source: `results/season-01/standings.json` and `dashboard/matchups.json`.

Animations: points bars grow from zero staggered by 60ms; matchup cells fade in row by row; hover highlight on leaderboard rows. All wrapped in `prefers-reduced-motion: no-preference`; reduced motion shows everything immediately.
