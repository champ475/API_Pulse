(() => {
  const TOKEN_KEY = 'apipulse_token';
  const ROLE_KEY = 'apipulse_role';

  const loginScreen = document.getElementById('login-screen');
  const dashboardScreen = document.getElementById('dashboard-screen');
  const loginForm = document.getElementById('login-form');
  const loginError = document.getElementById('login-error');
  const errorBanner = document.getElementById('error-banner');
  const rangeLabel = document.getElementById('range-label');
  const rangePicker = document.getElementById('range-picker');

  let currentRange = '24h';
  let refreshTimer = null;

  const RANGE_TO_HOURS = { '1h': 1, '24h': 24, '7d': 24 * 7, '30d': 24 * 30 };
  const RANGE_TO_GRANULARITY = { '1h': 'hour', '24h': 'hour', '7d': 'day', '30d': 'day' };
  const RANGE_TO_LABEL = { '1h': 'Last hour', '24h': 'Last 24 hours', '7d': 'Last 7 days', '30d': 'Last 30 days' };

  function getToken() { return localStorage.getItem(TOKEN_KEY); }

  function showError(message) {
    errorBanner.textContent = message;
    errorBanner.classList.remove('hidden');
  }

  function clearError() {
    errorBanner.classList.add('hidden');
  }

  async function api(path) {
    const res = await fetch(path, {
      headers: { Authorization: `Bearer ${getToken()}` },
    });
    if (res.status === 401 || res.status === 403) {
      logout();
      throw new Error('Session expired or insufficient permissions. Please sign in as an admin.');
    }
    if (!res.ok) {
      const body = await res.json().catch(() => ({}));
      throw new Error(body.message || `Request failed (${res.status})`);
    }
    return res.json();
  }

  function logout() {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(ROLE_KEY);
    if (refreshTimer) clearInterval(refreshTimer);
    dashboardScreen.classList.add('hidden');
    loginScreen.classList.remove('hidden');
  }

  loginForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    loginError.textContent = '';
    const email = document.getElementById('email').value;
    const password = document.getElementById('password').value;
    try {
      const res = await fetch('/api/auth/login', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email, password }),
      });
      if (!res.ok) {
        const body = await res.json().catch(() => ({}));
        throw new Error(body.message || 'Invalid email or password');
      }
      const data = await res.json();
      if (data.user.role !== 'ADMIN') {
        throw new Error('Only admin accounts can view the dashboard.');
      }
      localStorage.setItem(TOKEN_KEY, data.accessToken);
      localStorage.setItem(ROLE_KEY, data.user.role);
      enterDashboard();
    } catch (err) {
      loginError.textContent = err.message;
    }
  });

  document.getElementById('logout-btn').addEventListener('click', logout);
  document.getElementById('refresh-btn').addEventListener('click', loadAll);

  rangePicker.addEventListener('click', (e) => {
    const btn = e.target.closest('button[data-range]');
    if (!btn) return;
    currentRange = btn.dataset.range;
    [...rangePicker.children].forEach((b) => b.classList.toggle('active', b === btn));
    rangeLabel.textContent = RANGE_TO_LABEL[currentRange];
    loadAll();
  });

  function enterDashboard() {
    loginScreen.classList.add('hidden');
    dashboardScreen.classList.remove('hidden');
    loadAll();
    if (refreshTimer) clearInterval(refreshTimer);
    refreshTimer = setInterval(loadAll, 30000);
  }

  function currentRangeParams() {
    const hours = RANGE_TO_HOURS[currentRange];
    const to = new Date();
    const from = new Date(to.getTime() - hours * 3600 * 1000);
    return { from: from.toISOString(), to: to.toISOString(), granularity: RANGE_TO_GRANULARITY[currentRange] };
  }

  async function loadAll() {
    clearError();
    const { from, to, granularity } = currentRangeParams();
    const qs = `from=${encodeURIComponent(from)}&to=${encodeURIComponent(to)}`;
    try {
      const [summary, statusDist, topEndpoints, slowEndpoints, topUsers, timeline] = await Promise.all([
        api(`/api/analytics/summary?${qs}`),
        api(`/api/analytics/status-distribution?${qs}`),
        api(`/api/analytics/top-endpoints?${qs}&limit=8`),
        api(`/api/analytics/slowest-endpoints?${qs}&limit=8`),
        api(`/api/analytics/top-users?${qs}&limit=8`),
        api(`/api/analytics/traffic-timeline?${qs}&granularity=${granularity}`),
      ]);
      renderStats(summary);
      renderStatusChart(statusDist);
      renderBarChart('chart-top-endpoints', topEndpoints, {
        label: (d) => `${d.method} ${d.endpoint}`,
        value: (d) => d.requestCount,
        color: () => 'var(--series-1)',
        format: (v) => v.toLocaleString(),
      });
      renderBarChart('chart-slow-endpoints', slowEndpoints, {
        label: (d) => `${d.method} ${d.endpoint}`,
        value: (d) => d.averageDurationMs,
        color: () => 'var(--series-2)',
        format: (v) => `${Math.round(v)} ms`,
      });
      renderBarChart('chart-users', topUsers, {
        label: (d) => d.username,
        value: (d) => d.requestCount,
        color: () => 'var(--series-3)',
        format: (v) => v.toLocaleString(),
      });
      renderTimeline(timeline);
    } catch (err) {
      showError(err.message);
    }
  }

  function renderStats(summary) {
    document.getElementById('stat-total').textContent = summary.totalRequests.toLocaleString();
    document.getElementById('stat-avg').textContent = `${Math.round(summary.averageResponseTimeMs)} ms`;
    const errorRateEl = document.getElementById('stat-error-rate');
    errorRateEl.textContent = `${summary.errorRatePercent.toFixed(2)}%`;
    errorRateEl.className = 'value ' + (summary.errorRatePercent > 5 ? 'critical' : summary.errorRatePercent === 0 ? 'good' : '');
    document.getElementById('stat-error-count').textContent = summary.errorCount.toLocaleString();
  }

  function statusColor(statusCode) {
    if (statusCode < 300) return 'var(--status-good)';
    if (statusCode < 400) return 'var(--series-1)';
    if (statusCode < 500) return 'var(--status-warning)';
    return 'var(--status-critical)';
  }

  function renderStatusChart(items) {
    renderBarChart('chart-status', items, {
      label: (d) => String(d.statusCode),
      value: (d) => d.count,
      color: (d) => statusColor(d.statusCode),
      format: (v) => v.toLocaleString(),
    });
  }

  function renderBarChart(containerId, items, accessors) {
    const container = document.getElementById(containerId);
    container.innerHTML = '';
    if (!items || items.length === 0) {
      container.innerHTML = '<div class="chart-empty">No data for this time range</div>';
      return;
    }
    const max = Math.max(...items.map(accessors.value));
    items.forEach((item) => {
      const value = accessors.value(item);
      const pct = max > 0 ? Math.max((value / max) * 100, 2) : 2;

      const row = document.createElement('div');
      row.className = 'bar-row';

      const label = document.createElement('div');
      label.className = 'bar-label';
      label.textContent = accessors.label(item);
      label.title = accessors.label(item);

      const track = document.createElement('div');
      track.className = 'bar-track';
      const fill = document.createElement('div');
      fill.className = 'bar-fill';
      fill.style.width = pct + '%';
      fill.style.background = accessors.color(item);
      track.appendChild(fill);

      const valueEl = document.createElement('div');
      valueEl.className = 'bar-value';
      valueEl.textContent = accessors.format(value);

      row.appendChild(label);
      row.appendChild(track);
      row.appendChild(valueEl);
      container.appendChild(row);
    });
  }

  function renderTimeline(points) {
    const container = document.getElementById('chart-timeline');
    container.innerHTML = '';
    if (!points || points.length === 0) {
      container.innerHTML = '<div class="chart-empty">No data for this time range</div>';
      return;
    }

    const width = container.clientWidth || 800;
    const height = 220;
    const padding = { top: 12, right: 16, bottom: 24, left: 40 };
    const innerW = width - padding.left - padding.right;
    const innerH = height - padding.top - padding.bottom;

    const maxCount = Math.max(...points.map((p) => p.requestCount), 1);
    const xStep = points.length > 1 ? innerW / (points.length - 1) : 0;

    const coords = points.map((p, i) => ({
      x: padding.left + i * xStep,
      y: padding.top + innerH - (p.requestCount / maxCount) * innerH,
      point: p,
    }));

    const svgNs = 'http://www.w3.org/2000/svg';
    const svg = document.createElementNS(svgNs, 'svg');
    svg.setAttribute('width', '100%');
    svg.setAttribute('height', height);
    svg.setAttribute('viewBox', `0 0 ${width} ${height}`);

    for (let i = 0; i <= 3; i++) {
      const y = padding.top + (innerH / 3) * i;
      const line = document.createElementNS(svgNs, 'line');
      line.setAttribute('class', 'grid-line');
      line.setAttribute('x1', padding.left);
      line.setAttribute('x2', width - padding.right);
      line.setAttribute('y1', y);
      line.setAttribute('y2', y);
      svg.appendChild(line);

      const text = document.createElementNS(svgNs, 'text');
      text.setAttribute('x', padding.left - 8);
      text.setAttribute('y', y + 3);
      text.setAttribute('text-anchor', 'end');
      text.textContent = Math.round(maxCount - (maxCount / 3) * i);
      svg.appendChild(text);
    }

    const pathData = coords.map((c, i) => `${i === 0 ? 'M' : 'L'} ${c.x} ${c.y}`).join(' ');
    const path = document.createElementNS(svgNs, 'path');
    path.setAttribute('class', 'line-path');
    path.setAttribute('d', pathData);
    svg.appendChild(path);

    const labelEvery = Math.max(Math.ceil(coords.length / 8), 1);
    coords.forEach((c, i) => {
      const circle = document.createElementNS(svgNs, 'circle');
      circle.setAttribute('class', 'point');
      circle.setAttribute('cx', c.x);
      circle.setAttribute('cy', c.y);
      circle.setAttribute('r', 3);
      svg.appendChild(circle);

      if (i % labelEvery === 0 || i === coords.length - 1) {
        const text = document.createElementNS(svgNs, 'text');
        text.setAttribute('x', c.x);
        text.setAttribute('y', height - 6);
        text.setAttribute('text-anchor', 'middle');
        text.textContent = formatBucketLabel(c.point.bucket);
        svg.appendChild(text);
      }
    });

    const axisLine = document.createElementNS(svgNs, 'line');
    axisLine.setAttribute('class', 'axis-line');
    axisLine.setAttribute('x1', padding.left);
    axisLine.setAttribute('x2', width - padding.right);
    axisLine.setAttribute('y1', padding.top + innerH);
    axisLine.setAttribute('y2', padding.top + innerH);
    svg.appendChild(axisLine);

    container.style.position = 'relative';
    container.appendChild(svg);

    const tooltip = document.createElement('div');
    tooltip.className = 'chart-tooltip hidden';
    container.appendChild(tooltip);

    const hitArea = document.createElementNS(svgNs, 'rect');
    hitArea.setAttribute('x', padding.left);
    hitArea.setAttribute('y', padding.top);
    hitArea.setAttribute('width', innerW);
    hitArea.setAttribute('height', innerH);
    hitArea.setAttribute('fill', 'transparent');
    svg.appendChild(hitArea);

    hitArea.addEventListener('mousemove', (evt) => {
      const rect = svg.getBoundingClientRect();
      const scaleX = width / rect.width;
      const mouseX = (evt.clientX - rect.left) * scaleX;
      let nearest = coords[0];
      let minDist = Infinity;
      coords.forEach((c) => {
        const dist = Math.abs(c.x - mouseX);
        if (dist < minDist) { minDist = dist; nearest = c; }
      });
      tooltip.classList.remove('hidden');
      tooltip.style.left = (nearest.x / scaleX) + 'px';
      tooltip.style.top = (nearest.y / scaleX) + 'px';
      tooltip.textContent = `${formatBucketLabel(nearest.point.bucket, true)} — ${nearest.point.requestCount.toLocaleString()} requests`;
    });
    hitArea.addEventListener('mouseleave', () => tooltip.classList.add('hidden'));
  }

  function formatBucketLabel(iso, full = false) {
    const date = new Date(iso);
    if (full) return date.toLocaleString();
    if (currentRange === '1h' || currentRange === '24h') {
      return date.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
    }
    return date.toLocaleDateString([], { month: 'short', day: 'numeric' });
  }

  if (getToken()) {
    enterDashboard();
  }
})();
