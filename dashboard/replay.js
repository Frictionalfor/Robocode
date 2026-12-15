const PALETTE = ['#38bdf8', '#f97316', '#22c55e', '#e879f9', '#facc15', '#ef4444'];

async function initReplay() {
  const canvas = document.getElementById('arena');
  const ctx = canvas.getContext('2d');
  const playBtn = document.getElementById('playBtn');
  const heatBtn = document.getElementById('heatBtn');
  const scrubber = document.getElementById('scrubber');
  const tickLabel = document.getElementById('tickLabel');

  let data;
  try {
    const res = await fetch('replay-data.json');
    if (!res.ok) throw new Error('missing replay-data.json');
    data = await res.json();
  } catch (err) {
    ctx.fillStyle = '#94a3b8';
    ctx.font = '18px monospace';
    ctx.fillText('Run ReplayCapture.java to generate dashboard/replay-data.json', 40, 60);
    return;
  }

  canvas.width = data.width || 1000;
  canvas.height = data.height || 800;
  const frames = data.frames || [];
  scrubber.max = Math.max(0, frames.length - 1);

  let idx = 0;
  let playing = true;
  let showHeat = true;
  const colorMap = new Map();

  function colorFor(name) {
    if (!colorMap.has(name)) {
      colorMap.set(name, PALETTE[colorMap.size % PALETTE.length]);
    }
    return colorMap.get(name);
  }

  function render() {
    ctx.clearRect(0, 0, canvas.width, canvas.height);
    if (!frames.length) return;

    if (showHeat) {
      for (let i = 0; i <= idx; i++) {
        for (const r of frames[i].r) {
          ctx.fillStyle = colorFor(r.n) + '18';
          ctx.beginPath();
          ctx.arc(r.x, canvas.height - r.y, 10, 0, Math.PI * 2);
          ctx.fill();
        }
      }
    }

    const f = frames[idx];
    tickLabel.textContent = `Tick: ${f.t} (${idx + 1}/${frames.length})`;
    scrubber.value = idx;

    // Bullets
    ctx.fillStyle = '#fef08a';
    for (const b of f.b) {
      ctx.fillRect(b[0] - 2, canvas.height - b[1] - 2, 4, 4);
    }

    // Tanks
    for (const r of f.r) {
      const cy = canvas.height - r.y;
      const col = colorFor(r.n);
      ctx.save();
      ctx.translate(r.x, cy);
      ctx.rotate(r.h);
      ctx.fillStyle = col;
      ctx.fillRect(-16, -18, 32, 36);
      ctx.strokeStyle = '#ffffff';
      ctx.strokeRect(-16, -18, 32, 36);
      ctx.restore();

      ctx.fillStyle = '#f8fafc';
      ctx.font = '12px monospace';
      ctx.fillText(`${r.n} (${Math.round(r.e)})`, r.x - 36, cy - 24);
    }
  }

  playBtn.onclick = () => {
    playing = !playing;
    playBtn.textContent = playing ? 'Pause' : 'Play';
  };
  heatBtn.onclick = () => {
    showHeat = !showHeat;
    heatBtn.textContent = `Heat-Map: ${showHeat ? 'ON' : 'OFF'}`;
    render();
  };
  scrubber.oninput = () => {
    playing = false;
    playBtn.textContent = 'Play';
    idx = Number(scrubber.value);
    render();
  };

  setInterval(() => {
    if (playing && frames.length) {
      idx = (idx + 1) % frames.length;
      render();
    }
  }, 50);
  render();
}
initReplay();
