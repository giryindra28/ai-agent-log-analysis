/* ============================================
   AI Agent Log Analysis Dashboard — JavaScript
   ============================================ */

// ─── State Management ───
let metrics = {
    totalLogs: 0,
    errorCount: 0,
    warningCount: 0,
    infoCount: 0,
    logsByService: {},
    activeAlerts: [],
    errorRatePerMinute: 0
};

let categoryChart = null;
let serviceChart = null;
let logEventSource = null;
let alertEventSource = null;
let logCount = 0;
let reconnectAttempts = { logs: 0, alerts: 0 };
const MAX_LOG_ROWS = 100;
const MAX_ALERTS = 50;
let currentServiceFilter = 'all';

// ─── Initialize on DOM Load ───
document.addEventListener('DOMContentLoaded', () => {
    initCharts();
    loadInitialData();
    connectSSE();
    setupControls();
    startClock();
});

// ─── Clock ───
function startClock() {
    const el = document.getElementById('header-time');
    function tick() {
        const now = new Date();
        el.textContent = now.toLocaleTimeString('en-US', { hour12: false });
    }
    tick();
    setInterval(tick, 1000);
}

// ─── Chart.js Initialization ───
function initCharts() {
    const commonOptions = {
        responsive: true,
        maintainAspectRatio: false,
        plugins: {
            legend: {
                labels: {
                    color: '#94a3b8',
                    font: { family: "'Inter', sans-serif", size: 12, weight: '500' },
                    padding: 16,
                    usePointStyle: true,
                    pointStyleWidth: 10
                }
            },
            tooltip: {
                backgroundColor: 'rgba(15, 15, 26, 0.95)',
                titleColor: '#f1f5f9',
                bodyColor: '#94a3b8',
                borderColor: 'rgba(255, 255, 255, 0.08)',
                borderWidth: 1,
                cornerRadius: 8,
                padding: 12,
                titleFont: { family: "'Inter', sans-serif", weight: '600' },
                bodyFont: { family: "'Inter', sans-serif" },
                displayColors: true,
                boxPadding: 4
            }
        }
    };

    // Donut Chart — Category Distribution
    const catCtx = document.getElementById('category-chart').getContext('2d');
    categoryChart = new Chart(catCtx, {
        type: 'doughnut',
        data: {
            labels: ['Error', 'Warning', 'Info'],
            datasets: [{
                data: [0, 0, 0],
                backgroundColor: [
                    'rgba(239, 68, 68, 0.85)',
                    'rgba(245, 158, 11, 0.85)',
                    'rgba(34, 197, 94, 0.85)'
                ],
                borderColor: [
                    'rgba(239, 68, 68, 1)',
                    'rgba(245, 158, 11, 1)',
                    'rgba(34, 197, 94, 1)'
                ],
                borderWidth: 2,
                hoverBorderWidth: 3,
                hoverOffset: 8,
                spacing: 3
            }]
        },
        options: {
            ...commonOptions,
            cutout: '68%',
            plugins: {
                ...commonOptions.plugins,
                legend: {
                    ...commonOptions.plugins.legend,
                    position: 'bottom'
                }
            }
        }
    });

    // Bar Chart — Logs by Service
    const svcCtx = document.getElementById('service-chart').getContext('2d');
    serviceChart = new Chart(svcCtx, {
        type: 'bar',
        data: {
            labels: [],
            datasets: [{
                label: 'Log Count',
                data: [],
                backgroundColor: createGradientBars(svcCtx),
                borderColor: 'rgba(59, 130, 246, 0.6)',
                borderWidth: 1,
                borderRadius: 6,
                borderSkipped: false,
                maxBarThickness: 50
            }]
        },
        options: {
            ...commonOptions,
            plugins: {
                ...commonOptions.plugins,
                legend: { display: false }
            },
            scales: {
                x: {
                    grid: {
                        color: 'rgba(255, 255, 255, 0.04)',
                        drawBorder: false
                    },
                    ticks: {
                        color: '#94a3b8',
                        font: { family: "'Inter', sans-serif", size: 11 },
                        maxRotation: 45
                    }
                },
                y: {
                    beginAtZero: true,
                    grid: {
                        color: 'rgba(255, 255, 255, 0.04)',
                        drawBorder: false
                    },
                    ticks: {
                        color: '#64748b',
                        font: { family: "'Inter', sans-serif", size: 11 },
                        stepSize: 1,
                        precision: 0
                    }
                }
            }
        }
    });
}

function createGradientBars(ctx) {
    const gradient = ctx.createLinearGradient(0, 0, 0, 280);
    gradient.addColorStop(0, 'rgba(59, 130, 246, 0.8)');
    gradient.addColorStop(0.5, 'rgba(139, 92, 246, 0.6)');
    gradient.addColorStop(1, 'rgba(139, 92, 246, 0.2)');
    return gradient;
}

// ─── Load Initial Data ───
async function loadInitialData() {
    try {
        const response = await fetch('/api/dashboard/metrics');
        if (!response.ok) throw new Error(`HTTP ${response.status}`);
        const data = await response.json();
        updateMetrics(data);
        showToast('Dashboard data loaded', 'success');
    } catch (err) {
        console.error('Failed to load initial data:', err);
        showToast('Failed to load metrics — will retry on events', 'error');
    }
}

// ─── SSE Connections ───
function connectSSE() {
    connectLogStream();
    connectAlertStream();
}

function connectLogStream() {
    if (logEventSource) {
        logEventSource.close();
    }

    logEventSource = new EventSource('/api/dashboard/stream/logs');

    logEventSource.addEventListener('log', (event) => {
        try {
            const logEntry = JSON.parse(event.data);
            processLogEvent(logEntry);
        } catch (err) {
            console.error('Error parsing log event:', err);
        }
    });

    logEventSource.onopen = () => {
        reconnectAttempts.logs = 0;
        updateConnectionStatus(true);
        console.log('[SSE] Log stream connected');
    };

    logEventSource.onerror = () => {
        updateConnectionStatus(false);
        logEventSource.close();
        const delay = getReconnectDelay(reconnectAttempts.logs++);
        console.warn(`[SSE] Log stream disconnected. Reconnecting in ${delay}ms...`);
        setTimeout(connectLogStream, delay);
    };
}

function connectAlertStream() {
    if (alertEventSource) {
        alertEventSource.close();
    }

    alertEventSource = new EventSource('/api/dashboard/stream/alerts');

    alertEventSource.addEventListener('alert', (event) => {
        try {
            const alert = JSON.parse(event.data);
            addAlert(alert);
        } catch (err) {
            console.error('Error parsing alert event:', err);
        }
    });

    alertEventSource.onopen = () => {
        reconnectAttempts.alerts = 0;
        console.log('[SSE] Alert stream connected');
    };

    alertEventSource.onerror = () => {
        alertEventSource.close();
        const delay = getReconnectDelay(reconnectAttempts.alerts++);
        console.warn(`[SSE] Alert stream disconnected. Reconnecting in ${delay}ms...`);
        setTimeout(connectAlertStream, delay);
    };
}

function getReconnectDelay(attempt) {
    const base = 1000;
    const max = 30000;
    return Math.min(base * Math.pow(2, attempt), max);
}

function updateConnectionStatus(connected) {
    const dot = document.getElementById('status-dot');
    const text = document.getElementById('status-text');
    if (connected) {
        dot.className = 'status-dot connected';
        text.textContent = 'Connected';
        text.style.color = '#22c55e';
    } else {
        dot.className = 'status-dot disconnected';
        text.textContent = 'Reconnecting...';
        text.style.color = '#ef4444';
    }
}

// ─── Process Events ───
function processLogEvent(logEntry) {
    // Update metrics
    metrics.totalLogs++;

    const category = (logEntry.category || logEntry.predictedCategory || 'INFO').toUpperCase();
    if (category === 'ERROR') metrics.errorCount++;
    else if (category === 'WARNING') metrics.warningCount++;
    else metrics.infoCount++;

    const service = logEntry.service || logEntry.source || 'unknown';
    metrics.logsByService[service] = (metrics.logsByService[service] || 0) + 1;

    if (logEntry.errorRatePerMinute !== undefined) {
        metrics.errorRatePerMinute = logEntry.errorRatePerMinute;
    }

    // Update all UI
    updateMetricCards();
    updateCharts();
    updateServiceFilter(service);
    addLogRow(logEntry, category, service);
}

// ─── Update Metrics ───
function updateMetrics(data) {
    metrics.totalLogs = data.totalLogs || 0;
    metrics.errorCount = data.errorCount || 0;
    metrics.warningCount = data.warningCount || 0;
    metrics.infoCount = data.infoCount || 0;
    metrics.logsByService = data.logsByService || {};
    metrics.errorRatePerMinute = data.errorRatePerMinute || 0;

    if (data.activeAlerts && Array.isArray(data.activeAlerts)) {
        data.activeAlerts.forEach(alert => addAlert(alert));
    }

    updateMetricCards();
    updateCharts();

    // Populate service filter
    Object.keys(metrics.logsByService).forEach(svc => updateServiceFilter(svc));
}

function updateMetricCards() {
    animateValue('metric-total', metrics.totalLogs);
    animateValue('metric-errors', metrics.errorCount);
    animateValue('metric-warnings', metrics.warningCount);
    animateValue('metric-info', metrics.infoCount);

    // Error rate
    document.getElementById('error-rate-value').textContent = metrics.errorRatePerMinute.toFixed(1);

    // Percentage trends
    if (metrics.totalLogs > 0) {
        setTrend('trend-errors', ((metrics.errorCount / metrics.totalLogs) * 100).toFixed(1) + '%');
        setTrend('trend-warnings', ((metrics.warningCount / metrics.totalLogs) * 100).toFixed(1) + '%');
        setTrend('trend-info', ((metrics.infoCount / metrics.totalLogs) * 100).toFixed(1) + '%');
        setTrend('trend-total', metrics.totalLogs + ' total');
    }
}

function animateValue(elementId, newValue) {
    const el = document.getElementById(elementId);
    const current = parseInt(el.textContent.replace(/,/g, '')) || 0;
    if (current === newValue) return;

    el.textContent = newValue.toLocaleString();
    el.classList.add('updated');
    setTimeout(() => el.classList.remove('updated'), 400);
}

function setTrend(elementId, text) {
    const el = document.getElementById(elementId);
    const span = el.querySelector('span');
    if (span) span.textContent = text;
}

// ─── Update Charts ───
function updateCharts() {
    // Category donut
    categoryChart.data.datasets[0].data = [
        metrics.errorCount,
        metrics.warningCount,
        metrics.infoCount
    ];
    categoryChart.update('none');

    // Service bar
    const services = Object.keys(metrics.logsByService);
    const counts = Object.values(metrics.logsByService);

    serviceChart.data.labels = services.map(s => truncateLabel(s, 16));
    serviceChart.data.datasets[0].data = counts;

    // Generate colors per bar
    const colors = services.map((_, i) => {
        const hue = (220 + i * 35) % 360;
        return `hsla(${hue}, 70%, 55%, 0.75)`;
    });
    serviceChart.data.datasets[0].backgroundColor = colors;
    serviceChart.data.datasets[0].borderColor = colors.map(c => c.replace('0.75', '1'));

    serviceChart.update('none');
}

function truncateLabel(str, max) {
    return str.length > max ? str.substring(0, max) + '...' : str;
}

// ─── Service Filter ───
function updateServiceFilter(service) {
    const select = document.getElementById('service-filter');
    const existing = Array.from(select.options).map(o => o.value);
    if (!existing.includes(service)) {
        const opt = document.createElement('option');
        opt.value = service;
        opt.textContent = service;
        select.appendChild(opt);
    }
}

// ─── Add Log Row ───
function addLogRow(logEntry, category, service) {
    // Check service filter
    if (currentServiceFilter !== 'all' && service !== currentServiceFilter) return;

    const tbody = document.getElementById('log-table-body');

    // Remove empty state
    const emptyRow = tbody.querySelector('.empty-row');
    if (emptyRow) emptyRow.remove();

    const tr = document.createElement('tr');

    const time = logEntry.timestamp
        ? new Date(logEntry.timestamp).toLocaleTimeString('en-US', { hour12: false, hour: '2-digit', minute: '2-digit', second: '2-digit' })
        : new Date().toLocaleTimeString('en-US', { hour12: false, hour: '2-digit', minute: '2-digit', second: '2-digit' });

    const confidence = logEntry.confidence || logEntry.confidenceScore || 0;
    const confidencePercent = (confidence * 100).toFixed(1);
    const confidenceClass = confidence >= 0.8 ? 'confidence-high' : confidence >= 0.5 ? 'confidence-medium' : 'confidence-low';

    const message = logEntry.message || logEntry.originalLog || logEntry.logMessage || '—';

    tr.innerHTML = `
        <td class="col-time">${escapeHtml(time)}</td>
        <td class="col-service">${escapeHtml(service)}</td>
        <td class="col-category"><span class="category-badge category-${category}">${category}</span></td>
        <td class="col-message">${escapeHtml(truncateMessage(message, 120))}</td>
        <td class="col-confidence ${confidenceClass}">${confidencePercent}%</td>
    `;

    // Insert at top
    tbody.insertBefore(tr, tbody.firstChild);

    // Limit rows
    logCount++;
    while (tbody.children.length > MAX_LOG_ROWS) {
        tbody.removeChild(tbody.lastChild);
    }

    // Update count badge
    document.getElementById('log-count-badge').textContent = `${logCount} logs`;

    // Auto-scroll to top
    const wrapper = document.getElementById('log-table-wrapper');
    wrapper.scrollTop = 0;
}

function truncateMessage(msg, max) {
    return msg.length > max ? msg.substring(0, max) + '…' : msg;
}

function escapeHtml(str) {
    const div = document.createElement('div');
    div.textContent = str;
    return div.innerHTML;
}

// ─── Add Alert ───
function addAlert(alert) {
    const alertList = document.getElementById('alert-list');
    const emptyState = document.getElementById('alert-empty');
    if (emptyState) emptyState.style.display = 'none';

    const severity = (alert.severity || 'MEDIUM').toUpperCase();
    const message = alert.message || alert.description || 'Anomaly detected';
    const timestamp = alert.timestamp
        ? new Date(alert.timestamp).toLocaleTimeString('en-US', { hour12: false })
        : new Date().toLocaleTimeString('en-US', { hour12: false });
    const service = alert.service || alert.source || '—';
    const alertId = alert.id || Date.now();

    const div = document.createElement('div');
    div.className = 'alert-item';
    div.id = `alert-${alertId}`;
    div.innerHTML = `
        <span class="severity-badge severity-${severity}">${severity}</span>
        <div class="alert-body">
            <div class="alert-message">${escapeHtml(message)}</div>
            <div class="alert-meta">
                <span>🕐 ${timestamp}</span>
                <span>📡 ${escapeHtml(service)}</span>
            </div>
        </div>
        <div class="alert-actions">
            <button class="btn-acknowledge" onclick="acknowledgeAlert('${alertId}', this)">Acknowledge</button>
        </div>
    `;

    // Insert at top
    alertList.insertBefore(div, alertList.firstChild);

    // Limit alerts
    while (alertList.children.length > MAX_ALERTS + 1) { // +1 for empty state
        alertList.removeChild(alertList.lastChild);
    }

    // Update count
    const countEl = document.getElementById('alert-count');
    const activeCount = alertList.querySelectorAll('.alert-item:not(.acknowledged)').length;
    countEl.textContent = activeCount;

    // Toast
    const toastType = severity === 'CRITICAL' ? 'error' : severity === 'HIGH' ? 'warning' : 'info';
    showToast(`⚠️ ${severity}: ${truncateMessage(message, 60)}`, toastType);
}

function acknowledgeAlert(alertId, btn) {
    const item = document.getElementById(`alert-${alertId}`);
    if (item) {
        item.classList.add('acknowledged');
        btn.textContent = 'Acknowledged';
        btn.disabled = true;
        btn.style.opacity = '0.5';

        // Update count
        const alertList = document.getElementById('alert-list');
        const activeCount = alertList.querySelectorAll('.alert-item:not(.acknowledged)').length;
        document.getElementById('alert-count').textContent = activeCount;
    }
}
// Make accessible globally
window.acknowledgeAlert = acknowledgeAlert;

// ─── Toast Notifications ───
function showToast(message, type = 'info') {
    const container = document.getElementById('toast-container');

    const icons = {
        error: '<svg class="toast-icon" viewBox="0 0 24 24" fill="none" stroke="#ef4444" stroke-width="2"><circle cx="12" cy="12" r="10"/><line x1="15" y1="9" x2="9" y2="15"/><line x1="9" y1="9" x2="15" y2="15"/></svg>',
        warning: '<svg class="toast-icon" viewBox="0 0 24 24" fill="none" stroke="#f59e0b" stroke-width="2"><path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"/><line x1="12" y1="9" x2="12" y2="13"/><line x1="12" y1="17" x2="12.01" y2="17"/></svg>',
        success: '<svg class="toast-icon" viewBox="0 0 24 24" fill="none" stroke="#22c55e" stroke-width="2"><path d="M22 11.08V12a10 10 0 1 1-5.93-9.14"/><polyline points="22 4 12 14.01 9 11.01"/></svg>',
        info: '<svg class="toast-icon" viewBox="0 0 24 24" fill="none" stroke="#3b82f6" stroke-width="2"><circle cx="12" cy="12" r="10"/><line x1="12" y1="16" x2="12" y2="12"/><line x1="12" y1="8" x2="12.01" y2="8"/></svg>'
    };

    const toast = document.createElement('div');
    toast.className = `toast toast-${type}`;
    toast.innerHTML = `${icons[type] || icons.info}<span>${escapeHtml(message)}</span>`;

    container.appendChild(toast);

    // Auto-dismiss
    setTimeout(() => {
        toast.classList.add('toast-exit');
        setTimeout(() => toast.remove(), 300);
    }, 4000);

    // Limit toasts
    while (container.children.length > 5) {
        container.removeChild(container.firstChild);
    }
}

// ─── Controls Setup ───
function setupControls() {
    // Generate Logs
    document.getElementById('btn-generate').addEventListener('click', async function () {
        this.classList.add('loading');
        try {
            const resp = await fetch('/api/simulator/generate?count=20', { method: 'POST' });
            if (!resp.ok) throw new Error(`HTTP ${resp.status}`);
            showToast('Generated 20 log entries', 'success');
        } catch (err) {
            showToast('Failed to generate logs: ' + err.message, 'error');
        } finally {
            this.classList.remove('loading');
        }
    });

    // Error Burst
    document.getElementById('btn-burst').addEventListener('click', async function () {
        this.classList.add('loading');
        try {
            const resp = await fetch('/api/simulator/burst?count=10', { method: 'POST' });
            if (!resp.ok) throw new Error(`HTTP ${resp.status}`);
            showToast('🔥 Error burst triggered (10 errors)', 'warning');
        } catch (err) {
            showToast('Failed to trigger burst: ' + err.message, 'error');
        } finally {
            this.classList.remove('loading');
        }
    });

    // Service Filter
    document.getElementById('service-filter').addEventListener('change', function () {
        currentServiceFilter = this.value;
        // Clear current log table
        const tbody = document.getElementById('log-table-body');
        tbody.innerHTML = `
            <tr class="empty-row">
                <td colspan="5">
                    <div class="empty-state">
                        <p>Filter active: ${currentServiceFilter === 'all' ? 'Showing all services' : currentServiceFilter}</p>
                    </div>
                </td>
            </tr>
        `;
        logCount = 0;
        document.getElementById('log-count-badge').textContent = '0 logs';
        showToast(`Filter: ${currentServiceFilter === 'all' ? 'All services' : currentServiceFilter}`, 'info');
    });

    // Clear Logs
    document.getElementById('btn-clear-logs').addEventListener('click', () => {
        const tbody = document.getElementById('log-table-body');
        tbody.innerHTML = `
            <tr class="empty-row">
                <td colspan="5">
                    <div class="empty-state">
                        <p>Waiting for log events...</p>
                    </div>
                </td>
            </tr>
        `;
        logCount = 0;
        document.getElementById('log-count-badge').textContent = '0 logs';
        showToast('Log table cleared', 'info');
    });
}
