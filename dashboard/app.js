const ROBOT_ICONS = {
  KIL: `<svg class="robot-icon" viewBox="0 0 24 24" fill="none" stroke="var(--kil)" stroke-width="2"><rect x="4" y="8" width="16" height="10" rx="2"/><rect x="7" y="4" width="10" height="6" rx="1"/><circle cx="7" cy="15" r="2" fill="var(--kil)"/><circle cx="17" cy="15" r="2" fill="var(--kil)"/></svg>`,
  AGY: `<svg class="robot-icon" viewBox="0 0 24 24" fill="none" stroke="var(--agy)" stroke-width="2"><path d="M12 2 L20 8 L20 16 L12 22 L4 16 L4 8 Z"/><line x1="12" y1="8" x2="12" y2="16"/><line x1="8" y1="12" x2="16" y2="12"/></svg>`,
  COD: `<svg class="robot-icon" viewBox="0 0 24 24" fill="none" stroke="var(--cod)" stroke-width="2"><circle cx="12" cy="12" r="8"/><path d="M12 6 v6 l4 4"/><circle cx="12" cy="12" r="2" fill="var(--cod)"/></svg>`,
  COP: `<svg class="robot-icon" viewBox="0 0 24 24" fill="none" stroke="var(--cop)" stroke-width="2"><path d="M12 3 L4 9 v6 l8 6 8-6 v-6 Z"/><line x1="12" y1="3" x2="12" y2="15"/></svg>`,
};

const TEAM_COLORS = {
  KIL: 'var(--kil)',
  AGY: 'var(--agy)',
  COD: 'var(--cod)',
  COP: 'var(--cop)',
};

async function load() {
  try {
    const [sRes, mRes] = await Promise.all([
      fetch('../results/season-01/standings.json'),
      fetch('matchups.json')
    ]);
    if (!sRes.ok || !mRes.ok) throw new Error('fetch failed');
    const standings = await sRes.json();
    const matchups = await mRes.json();
    const tbody = document.querySelector('#lb tbody');
    standings.standings.forEach((s, i) => {
      const tr = document.createElement('tr');
      tr.style.animationDelay = `${i * 60}ms`;
      tr.innerHTML = `<td class="rank center">${s.place}</td><td class="center">${ROBOT_ICONS[s.code]} ${s.code}</td><td class="center">${s.name}</td><td class="num mono center">${s.league_points}</td><td><div class="bar" style="transition-delay:${i*60}ms" data-w="${s.league_points}"></div></td>`;
      tbody.appendChild(tr);
    });
    requestAnimationFrame(() => {
      document.querySelectorAll('.bar').forEach(b => {
        const max = Math.max(...standings.standings.map(s=>s.league_points)) || 1;
        b.style.width = (b.dataset.w / max * 100) + '%';
      });
    });
    // chart
    const chart = document.querySelector('#chart');
    const maxPts = Math.max(...standings.standings.map(s=>s.league_points)) || 1;
    standings.standings.forEach((s, i) => {
      const row = document.createElement('div');
      row.className = 'chart-row';
      row.style.animationDelay = `${i * 60}ms`;
      row.innerHTML = `<div class="chart-label">${ROBOT_ICONS[s.code]} ${s.code}</div><div class="chart-bar"><div class="chart-fill" style="background:${TEAM_COLORS[s.code]}; transition-delay:${i*60}ms" data-w="${s.league_points}"></div></div><div class="mono" style="min-width:3rem;text-align:right">${s.league_points}</div>`;
      chart.appendChild(row);
    });
    requestAnimationFrame(() => {
      document.querySelectorAll('.chart-fill').forEach(b => {
        b.style.width = (b.dataset.w / maxPts * 100) + '%';
      });
    });
    const mu = document.querySelector('#mu');
    Object.keys(matchups).sort().forEach((m, i) => {
      const cell = document.createElement('div');
      cell.className = 'matchup-cell';
      cell.style.transitionDelay = (i * 80) + 'ms';
      const counts = matchups[m];
      const codes = Object.keys(counts);
      if (codes.length === 1) {
        cell.innerHTML = `<strong>${m}</strong><div class="mono">${ROBOT_ICONS[codes[0]]} ${codes[0]} ${counts[codes[0]]} – 0</div>`;
      } else if (codes.length === 2) {
        const [a, b] = codes;
        const winner = counts[a] > counts[b] ? a : b;
        const loser = winner === a ? b : a;
        cell.innerHTML = `<strong>${m}</strong><div class="mono"><span class="winner">${ROBOT_ICONS[winner]} ${winner} ${counts[winner]}</span> – ${ROBOT_ICONS[loser]} ${loser} ${counts[loser]}</div>`;
      } else {
        cell.innerHTML = `<strong>${m}</strong><div class="mono">draw</div>`;
      }
      mu.appendChild(cell);
      requestAnimationFrame(() => { cell.style.opacity = '1'; cell.style.transform = 'translateY(0)'; });
    });
  } catch (e) {
    document.body.insertAdjacentHTML('beforeend', '<p class="error">Failed to load data.</p>');
  }

  try {
    const aRes = await fetch('army-standings.json');
    if (aRes.ok) {
      const armyData = await aRes.json();
      const meta = document.querySelector('#army-meta');
      if (meta) {
        meta.textContent = `${armyData.battle} · ${armyData.rounds} rounds · ${armyData.generated_at_utc}`;
      }
      const armyBody = document.querySelector('#army-lb tbody');
      const maxArmy = Math.max(...armyData.standings.map(r => r.total_score), 1);
      armyData.standings.forEach((r, idx) => {
        const tr = document.createElement('tr');
        tr.style.animationDelay = `${idx * 45}ms`;
        const pct = Math.round((r.total_score / maxArmy) * 100);
        tr.innerHTML = `<td class="rank center">${r.rank}</td><td class="mono">${r.robot}</td><td class="num mono center">${r.total_score} (${r.score_pct}%)</td><td class="num mono center">${r.firsts}</td><td class="num mono center">${r.bullet_dmg}</td><td><div class="bar" style="width:${pct}%"></div></td>`;
        armyBody.appendChild(tr);
      });
    }
  } catch (_) {
    const meta = document.querySelector('#army-meta');
    if (meta) meta.textContent = 'Run scripts/run_gauntlet.py or CI to populate gauntlet standings.';
  }
}
load();
