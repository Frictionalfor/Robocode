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
      tr.innerHTML = `<td class="rank">${s.place}</td><td>${s.code}</td><td>${s.name}</td><td class="num mono">${s.league_points}</td><td><div class="bar" style="transition-delay:${i*60}ms" data-w="${s.league_points}"></div></td>`;
      tbody.appendChild(tr);
    });
    requestAnimationFrame(() => {
      document.querySelectorAll('.bar').forEach(b => {
        const max = Math.max(...standings.standings.map(s=>s.league_points)) || 1;
        b.style.width = (b.dataset.w / max * 100) + '%';
      });
    });
    const mu = document.querySelector('#mu');
    Object.keys(matchups).forEach((m, i) => {
      const cell = document.createElement('div');
      cell.className = 'matchup-cell';
      cell.style.transitionDelay = (i * 60) + 'ms';
      cell.innerHTML = `<strong>${m}</strong><div class="mono">${JSON.stringify(matchups[m])}</div>`;
      mu.appendChild(cell);
      requestAnimationFrame(() => { cell.style.opacity = '1'; });
    });
  } catch (e) {
    document.body.insertAdjacentHTML('beforeend', '<p>Failed to load data.</p>');
  }
}
load();
