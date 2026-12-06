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
      tr.innerHTML = `<td class="rank center">${s.place}</td><td class="center">${s.code}</td><td class="center">${s.name}</td><td class="num mono center">${s.league_points}</td><td><div class="bar" style="transition-delay:${i*60}ms" data-w="${s.league_points}"></div></td>`;
      tbody.appendChild(tr);
    });
    requestAnimationFrame(() => {
      document.querySelectorAll('.bar').forEach(b => {
        const max = Math.max(...standings.standings.map(s=>s.league_points)) || 1;
        b.style.width = (b.dataset.w / max * 100) + '%';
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
        cell.innerHTML = `<strong>${m}</strong><div class="mono">${codes[0]} ${counts[codes[0]]} – 0</div>`;
      } else if (codes.length === 2) {
        const [a, b] = codes;
        const winner = counts[a] > counts[b] ? a : b;
        const loser = winner === a ? b : a;
        cell.innerHTML = `<strong>${m}</strong><div class="mono"><span class="winner">${winner} ${counts[winner]}</span> – ${loser} ${counts[loser]}</div>`;
      } else {
        cell.innerHTML = `<strong>${m}</strong><div class="mono">draw</div>`;
      }
      mu.appendChild(cell);
      requestAnimationFrame(() => { cell.style.opacity = '1'; cell.style.transform = 'translateY(0)'; });
    });
  } catch (e) {
    document.body.insertAdjacentHTML('beforeend', '<p class="error">Failed to load data.</p>');
  }
}
load();
