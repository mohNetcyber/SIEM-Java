/**
 * SIEM Dashboard - Main JavaScript
 * Handles WebSocket connections, real-time updates, charts, and UI interactions
 */

// Global state
let chartHour = null;
let chartType = null;
let stompClient = null;
let autoRefreshInterval = null;
let allLogs = [];
let logKeys = new Set(); // track unique log keys to avoid duplicates
let currentPage = 1;
let pageSize = 10;
let sortConfig = { key: null, direction: 'none' };
let isInitialLoadDone = false; // Track if initial load is complete

// Chart.js global configuration
Chart.defaults.font.family = "Inter, sans-serif";
Chart.defaults.color = "#475569";

/* ========================================
   Date/Time Formatting Utilities
   ======================================== */

/**
 * Format a timestamp to a readable time string (HH:mm:ss)
 * Handles multiple input formats: ISO string, Date object, Java LocalDateTime array
 */
function formatTime(timestamp) {
    if (!timestamp) return '-';
    
    try {
        // Handle Java LocalDateTime array format [year, month, day, hour, minute, second, nano]
        if (Array.isArray(timestamp)) {
            const [year, month, day, hour = 0, minute = 0, second = 0] = timestamp;
            return `${pad(hour)}:${pad(minute)}:${pad(second)}`;
        }
        
        // Handle ISO string or other string formats
        if (typeof timestamp === 'string') {
            // Already formatted as HH:mm:ss
            if (/^\d{2}:\d{2}:\d{2}$/.test(timestamp)) {
                return timestamp;
            }
            
            // Try parsing as date
            const date = new Date(timestamp);
            if (!isNaN(date.getTime())) {
                return `${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`;
            }
            
            // Return as-is if can't parse
            return timestamp;
        }
        
        // Handle Date object
        if (timestamp instanceof Date) {
            return `${pad(timestamp.getHours())}:${pad(timestamp.getMinutes())}:${pad(timestamp.getSeconds())}`;
        }
        
        // Handle Unix timestamp (milliseconds)
        if (typeof timestamp === 'number') {
            const date = new Date(timestamp);
            return `${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`;
        }
        
        return '-';
    } catch (e) {
        console.error('Error formatting time:', e);
        return '-';
    }
}

/**
 * Format a timestamp to date and time (DD/MM/YYYY HH:mm:ss)
 */
function formatDateTime(timestamp) {
    if (!timestamp) return '-';
    
    try {
        if (Array.isArray(timestamp)) {
            const [year, month, day, hour = 0, minute = 0, second = 0] = timestamp;
            return `${pad(day)}/${pad(month)}/${year} ${pad(hour)}:${pad(minute)}:${pad(second)}`;
        }
        
        const date = timestamp instanceof Date ? timestamp : new Date(timestamp);
        if (!isNaN(date.getTime())) {
            return `${pad(date.getDate())}/${pad(date.getMonth() + 1)}/${date.getFullYear()} ${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`;
        }
        
        return timestamp;
    } catch (e) {
        return '-';
    }
}

/**
 * Format relative time (e.g., "2 min ago", "1 hour ago")
 */
function formatRelativeTime(timestamp) {
    if (!timestamp) return '-';
    
    try {
        let date;
        if (Array.isArray(timestamp)) {
            const [year, month, day, hour = 0, minute = 0, second = 0] = timestamp;
            date = new Date(year, month - 1, day, hour, minute, second);
        } else {
            date = timestamp instanceof Date ? timestamp : new Date(timestamp);
        }
        
        if (isNaN(date.getTime())) return '-';
        
        const now = new Date();
        const diffMs = now - date;
        const diffSec = Math.floor(diffMs / 1000);
        const diffMin = Math.floor(diffSec / 60);
        const diffHour = Math.floor(diffMin / 60);
        const diffDay = Math.floor(diffHour / 24);
        
        if (diffSec < 60) return 'Just now';
        if (diffMin < 60) return `${diffMin} min ago`;
        if (diffHour < 24) return `${diffHour}h ago`;
        if (diffDay < 7) return `${diffDay}d ago`;
        
        return formatDateTime(timestamp);
    } catch (e) {
        return '-';
    }
}

/**
 * Pad number with leading zero
 */
function pad(num) {
    return String(num).padStart(2, '0');
}

// Legacy alias for compatibility
const formatTimestamp = formatTime;

/* ========================================
   DOM Ready - Initialize Everything
   ======================================== */
document.addEventListener("DOMContentLoaded", () => {
    initTheme();
    initWebSocket();
    initCharts();
    initEventListeners();
    initPagination();
    initSorting();
    loadInitialLogs(); // Load initial logs from Thymeleaf or API
    initAutoRefresh(); // Initialize auto-refresh AFTER initial load
});

/* ========================================
   WebSocket Connection
   ======================================== */
function initWebSocket() {
    const statusEl = document.getElementById('connectionStatus');
    
    try {
        const socket = new SockJS('/ws-logs');
        stompClient = Stomp.over(socket);
        
        // Disable debug logging in production
        stompClient.debug = null;

        stompClient.connect({}, 
            // Success callback
            (frame) => {
                console.log("✔ WebSocket connected");
                updateConnectionStatus('connected');
                
                // Subscribe to logs topic
                stompClient.subscribe('/topic/logs', (message) => {
                    try {
                        const log = JSON.parse(message.body);
                        addRealTimeLog(log);
                    } catch (e) {
                        console.error("Error parsing log message:", e);
                    }
                });

                // Subscribe to alerts topic
                stompClient.subscribe('/topic/alerts', (message) => {
                    try {
                        const alert = JSON.parse(message.body);
                        addRealTimeAlert(alert);
                    } catch (e) {
                        console.error("Error parsing alert message:", e);
                    }
                });
            },
            // Error callback
            (error) => {
                console.error("WebSocket connection error:", error);
                updateConnectionStatus('disconnected');
                // Attempt reconnection after 5 seconds
                setTimeout(initWebSocket, 5000);
            }
        );
    } catch (error) {
        console.error("Failed to initialize WebSocket:", error);
        updateConnectionStatus('disconnected');
    }
}

function updateConnectionStatus(status) {
    const statusEl = document.getElementById('connectionStatus');
    if (!statusEl) return;

    const dot = statusEl.querySelector('.status-dot');
    const text = statusEl.querySelector('.status-text');
    
    if (dot && text) {
        dot.className = 'status-dot ' + status;
        text.textContent = status === 'connected' ? 'Connected' : 'Disconnected';
    }
}

/**
 * Build a stable unique key for a log to deduplicate messages
 */
function getLogKey(log) {
    // Prefer server-provided unique id if available (more robust)
    const id = (log.id || log.uuid || log._id);
    if (id) return String(id);

    const time = formatTimestamp(log.time) || (log.time || '-');
    const src = (log.src || log.srcIP || '').trim();
    const dst = (log.dst || log.dstIP || '').trim();
    const port = String(log.port || '-').trim();
    const action = (log.action || '-').trim();
    return `${time}|${src}|${dst}|${port}|${action}`;
}

/* ========================================
   Real-time Log Updates
   ======================================== */
function addRealTimeLog(log) {
    const tbody = document.getElementById("realTimeLogs");
    if (!tbody) return;

    try {
        // Normalize common fields
        if (log.srcIP && !log.src) log.src = log.srcIP;
        if (log.dstIP && !log.dst) log.dst = log.dstIP;

        // Preserve id if present
        if (!log.id && (log.uuid || log._id)) {
            log.id = log.uuid || log._id;
        }

        // Normalize time to readable format for consistency
        if (log.time) {
            log.time = formatTimestamp(log.time);
        } else {
            log.time = '-';
        }

        const key = getLogKey(log);
        // Skip duplicates
        if (logKeys.has(key)) return;

        // Add to internal array and key set
        allLogs.unshift(log);
        logKeys.add(key);

        // Keep only last 1000 logs in memory and maintain keys set
        if (allLogs.length > 1000) {
            const removed = allLogs.pop();
            try {
                logKeys.delete(getLogKey(removed));
            } catch (e) {}
        }

        // Update KPI
        const kpiLogs = document.getElementById("kpi-logs");
        if (kpiLogs) {
            const current = parseInt(kpiLogs.textContent) || 0;
            kpiLogs.textContent = current + 1;
        }

        // Render current page
        renderLogsTable();
    } catch (e) {
        console.error('Error handling real-time log:', e);
    }
}

function addRealTimeAlert(alert) {
    const tbody = document.getElementById("alertsBody");
    if (!tbody) return;

    const tr = document.createElement("tr");
    tr.classList.add("highlight");
    tr.innerHTML = `
        <td>${escapeHtml(alert.time || '-')}</td>
        <td>${escapeHtml(alert.type || '-')}</td>
        <td>${escapeHtml(alert.sourceIp || '-')}</td>
        <td><span class="sev sev-${(alert.severity || 'low').toLowerCase()}">${escapeHtml(alert.severity || '-')}</span></td>
    `;

    tbody.prepend(tr);

    // Remove old alerts if more than 10
    while (tbody.children.length > 10) {
        tbody.removeChild(tbody.lastChild);
    }

    // Update KPI
    const kpiAlerts = document.getElementById("kpi-alerts");
    if (kpiAlerts) {
        const current = parseInt(kpiAlerts.textContent) || 0;
        kpiAlerts.textContent = current + 1;
    }
}

function renderLogsTable() {
    const tbody = document.getElementById("realTimeLogs");
    if (!tbody) return;

    // Sort logs if needed
    let sortedLogs = [...allLogs];
    if (sortConfig.key && sortConfig.direction !== 'none') {
        sortedLogs.sort((a, b) => {
            const aVal = a[sortConfig.key] || '';
            const bVal = b[sortConfig.key] || '';
            const comparison = String(aVal).localeCompare(String(bVal));
            return sortConfig.direction === 'asc' ? comparison : -comparison;
        });
    }

    // Paginate
    const start = (currentPage - 1) * pageSize;
    const end = start + pageSize;
    const paginatedLogs = sortedLogs.slice(start, end);

    // Clear and render
    tbody.innerHTML = '';
    paginatedLogs.forEach((log, index) => {
        const tr = document.createElement("tr");
        if (index === 0 && currentPage === 1) {
            tr.classList.add("highlight");
        }
        
        const severity = (log.severity || 'low').toLowerCase();
        tr.innerHTML = `
            <td>${escapeHtml(log.time || '-')}</td>
            <td>${escapeHtml(log.src || log.srcIP || '-')}</td>
            <td>${escapeHtml(log.dst || log.dstIP || '-')}</td>
            <td>${escapeHtml(log.port || '-')}</td>
            <td>${escapeHtml(log.action || '-')}</td>
            <td><span class="sev sev-${severity}">${escapeHtml(log.severity || '-')}</span></td>
        `;
        tbody.appendChild(tr);
    });

    // Update pagination info
    updatePaginationInfo(sortedLogs.length);
}

/* ========================================
   Chart Initialization
   ======================================== */
function initCharts() {
    initHourChart();
    initTypeChart();
}

function initHourChart() {
    const ctx = document.getElementById("chartHour");
    if (!ctx) return;

    // Use Thymeleaf-injected data or defaults
    const labels = (typeof hourLabels !== "undefined" && hourLabels.length > 0) ? hourLabels : generateDefaultHourLabels();
    const data = (typeof hourData !== "undefined" && hourData.length > 0) ? hourData : new Array(24).fill(0);

    chartHour = new Chart(ctx, {
        type: "line",
        data: {
            labels: labels,
            datasets: [{
                label: "Logs reçus",
                data: data,
                fill: true,
                borderWidth: 2,
                tension: 0.4,
                borderColor: "rgba(37,99,235,0.9)",
                backgroundColor: "rgba(37,99,235,0.15)",
                pointRadius: 3,
                pointHoverRadius: 6,
                pointBackgroundColor: "rgba(37,99,235,1)"
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            interaction: {
                intersect: false,
                mode: 'index'
            },
            plugins: {
                legend: { display: false },
                tooltip: {
                    backgroundColor: 'rgba(15,23,42,0.9)',
                    titleColor: '#fff',
                    bodyColor: '#cbd5e1',
                    padding: 12,
                    cornerRadius: 8
                }
            },
            scales: {
                y: {
                    beginAtZero: true,
                    grid: { color: 'rgba(148,163,184,0.1)' }
                },
                x: {
                    grid: { display: false }
                }
            }
        }
    });
}

function initTypeChart() {
    const ctx = document.getElementById("chartType");
    if (!ctx) return;

    // Use Thymeleaf-injected data or defaults
    const labels = (typeof typeLabels !== "undefined" && typeLabels.length > 0) ? typeLabels : ['AUTH', 'FIREWALL', 'NETWORK', 'SYSTEM'];
    const data = (typeof typeCounts !== "undefined" && typeCounts.length > 0) ? typeCounts : [25, 30, 20, 25];

    chartType = new Chart(ctx, {
        type: "doughnut",
        data: {
            labels: labels,
            datasets: [{
                data: data,
                backgroundColor: [
                    "rgba(37,99,235,0.85)",
                    "rgba(6,182,212,0.85)",
                    "rgba(245,158,11,0.85)",
                    "rgba(16,185,129,0.85)",
                    "rgba(148,163,184,0.85)",
                    "rgba(124,58,237,0.85)"
                ],
                borderWidth: 2,
                borderColor: 'rgba(255,255,255,0.8)'
            }]
        },
		options: {
		responsive: true,
		  maintainAspectRatio: false,
		  cutout: '60%',
		  plugins: {
		    legend: {
		      position: 'bottom',
		      labels: {
		        boxWidth: 10,
		        padding: 8,
		        font: { size: 11 }
		      }
		    }
		  }
		}

    });
}

function generateDefaultHourLabels() {
    return Array.from({ length: 24 }, (_, i) => `${i}:00`);
}

/* ========================================
   Theme Management
   ======================================== */
function initTheme() {
    const savedTheme = localStorage.getItem('siem-theme') || 'light';
    setTheme(savedTheme);

    const themeToggle = document.getElementById('themeToggle');
    if (themeToggle) {
        themeToggle.addEventListener('click', toggleTheme);
        themeToggle.addEventListener('keypress', (e) => {
            if (e.key === 'Enter' || e.key === ' ') {
                e.preventDefault();
                toggleTheme();
            }
        });
    }
}

function setTheme(theme) {
    document.body.setAttribute('data-theme', theme);
    localStorage.setItem('siem-theme', theme);
    
    const themeToggle = document.getElementById('themeToggle');
    if (themeToggle) {
        const themeLabel = themeToggle.querySelector('.theme-label');
        const themeIcon = themeToggle.querySelector('.theme-icon');
        
        if (themeLabel && themeIcon) {
            if (theme === 'dark') {
                themeLabel.textContent = 'Light Mode';
                themeIcon.textContent = '☀️';
            } else {
                themeLabel.textContent = 'Dark Mode';
                themeIcon.textContent = '🌙';
            }
        }
    }

    // Update chart colors for theme
    updateChartTheme(theme);
}

function toggleTheme() {
    const currentTheme = document.body.getAttribute('data-theme');
    const newTheme = currentTheme === 'light' ? 'dark' : 'light';
    setTheme(newTheme);
}

function updateChartTheme(theme) {
    const textColor = theme === 'dark' ? '#cbd5e1' : '#475569';
    Chart.defaults.color = textColor;
    
    if (chartHour) chartHour.update();
    if (chartType) chartType.update();
}

/* ========================================
   Event Listeners
   ======================================== */
function initEventListeners() {
    // Sidebar toggle
    const toggleSidebar = document.getElementById('toggleSidebar');
    const sidebar = document.getElementById('sidebar');
    if (toggleSidebar && sidebar) {
        toggleSidebar.addEventListener('click', () => {
            sidebar.classList.toggle('collapsed');
        });
    }

    // Global search
    const globalSearch = document.getElementById('globalSearch');
    if (globalSearch) {
        globalSearch.addEventListener('input', debounce(handleGlobalSearch, 300));
    }

    // Filter controls
    const applyFilters = document.getElementById('applyFilters');
    if (applyFilters) {
        applyFilters.addEventListener('click', applyLogFilters);
    }

    const resetFilters = document.getElementById('resetFilters');
    if (resetFilters) {
        resetFilters.addEventListener('click', resetAllFilters);
    }

    // Export CSV
    const exportCsv = document.getElementById('exportCsv');
    if (exportCsv) {
        exportCsv.addEventListener('click', exportToCSV);
    }

    // Refresh logs button
    const refreshLogs = document.getElementById('refreshLogs');
    if (refreshLogs) {
        refreshLogs.addEventListener('click', handleManualRefresh);
    }

    // Range select for chart
    const rangeSelect = document.getElementById('rangeSelect');
    if (rangeSelect) {
        rangeSelect.addEventListener('change', handleRangeChange);
    }

    // Page size select
    const pageSizeSelect = document.getElementById('pageSize');
    if (pageSizeSelect) {
        pageSizeSelect.addEventListener('change', (e) => {
            pageSize = parseInt(e.target.value, 10);
            currentPage = 1;
            renderLogsTable();
        });
    }
}

/* ========================================
   Auto-refresh
   ======================================== */
function initAutoRefresh() {
    const autoSel = document.getElementById("autoRefreshSelect");
    if (!autoSel) return;

    // Handle change event
    autoSel.addEventListener("change", () => {
        setupAutoRefresh(parseInt(autoSel.value, 10));
    });

    // DON'T auto-start - wait for user action or let them choose
    // If you want auto-start, uncomment below:
    // const defaultMs = parseInt(autoSel.value || "0", 10);
    // if (defaultMs > 0) {
    //     setupAutoRefresh(defaultMs);
    // }
}

function setupAutoRefresh(ms) {
    // Clear existing interval first
    if (autoRefreshInterval) {
        clearInterval(autoRefreshInterval);
        autoRefreshInterval = null;
    }
    
    // Set new interval if ms > 0
    if (ms > 0) {
        console.log(`✔ Auto-refresh enabled: ${ms/1000}s`);
        autoRefreshInterval = setInterval(() => {
            fetchAndUpdateDashboard();
        }, ms);
    } else {
        console.log("✔ Auto-refresh disabled");
    }
}

/* ========================================
   Pagination
   ======================================== */
function initPagination() {
    const prevBtn = document.getElementById('prevPage');
    const nextBtn = document.getElementById('nextPage');

    if (prevBtn) {
        prevBtn.addEventListener('click', () => {
            if (currentPage > 1) {
                currentPage--;
                renderLogsTable();
            }
        });
    }

    if (nextBtn) {
        nextBtn.addEventListener('click', () => {
            const totalPages = Math.ceil(allLogs.length / pageSize);
            if (currentPage < totalPages) {
                currentPage++;
                renderLogsTable();
            }
        });
    }
}

function updatePaginationInfo(totalItems) {
    const pageInfo = document.getElementById('pageInfo');
    const prevBtn = document.getElementById('prevPage');
    const nextBtn = document.getElementById('nextPage');
    
    const totalPages = Math.max(1, Math.ceil(totalItems / pageSize));
    
    if (pageInfo) {
        pageInfo.textContent = `Page ${currentPage} of ${totalPages}`;
    }
    
    if (prevBtn) {
        prevBtn.disabled = currentPage <= 1;
    }
    
    if (nextBtn) {
        nextBtn.disabled = currentPage >= totalPages;
    }
}

/* ========================================
   Sorting
   ======================================== */
function initSorting() {
    const sortableHeaders = document.querySelectorAll('th.sortable');
    sortableHeaders.forEach(header => {
        header.addEventListener('click', () => {
            const key = header.dataset.key;
            handleSort(key, header);
        });
    });
}

function handleSort(key, headerEl) {
    // Toggle sort direction
    const directions = ['none', 'asc', 'desc'];
    let currentIdx = directions.indexOf(sortConfig.key === key ? sortConfig.direction : 'none');
    let nextIdx = (currentIdx + 1) % directions.length;
    
    sortConfig.key = key;
    sortConfig.direction = directions[nextIdx];

    // Update UI
    document.querySelectorAll('th.sortable').forEach(th => {
        th.dataset.sort = 'none';
        const icon = th.querySelector('.sort-icon');
        if (icon) icon.textContent = '▲▼';
    });

    headerEl.dataset.sort = sortConfig.direction;
    const icon = headerEl.querySelector('.sort-icon');
    if (icon) {
        icon.textContent = sortConfig.direction === 'asc' ? '▲' : 
                          sortConfig.direction === 'desc' ? '▼' : '▲▼';
    }

    currentPage = 1;
    renderLogsTable();
}

/* ========================================
   API Calls
   ======================================== */
async function fetchAndUpdateDashboard() {
    try {
        const res = await fetch("/api/dashboard/summary");
        if (!res.ok) throw new Error(`HTTP ${res.status}`);
        
        const json = await res.json();
        updateDashboardData(json);
    } catch (err) {
        console.error("Dashboard refresh error:", err);
    }
}

function updateDashboardData(json) {
    // Update KPIs
    setText("#kpi-logs", json.totalLogs);
    setText("#kpi-alerts", json.activeAlerts);
    setText("#kpi-critical", json.criticalIncidents);
    setText("#kpi-topip", json.suspectIpCount);
    setText("#blockedIps", json.blockedIps || 0);

    // Update severity bars
    updateSeverityBars(json);

    // Update charts
    if (chartHour && json.hourLabels && json.hourData) {
        chartHour.data.labels = json.hourLabels;
        chartHour.data.datasets[0].data = json.hourData;
        chartHour.update('none');
    }

    if (chartType && json.typeLabels && json.typeCounts) {
        chartType.data.labels = json.typeLabels;
        chartType.data.datasets[0].data = json.typeCounts;
        chartType.update('none');
    }

    // Update tables
    updateTopIpsTable(json.topIps);
    updateAlertsTable(json.recentAlerts);
    updateDevicesTable(json.devices);
}

function updateSeverityBars(json) {
    const severities = ['Crit', 'High', 'Med', 'Low'];
    severities.forEach(sev => {
        const pctKey = `pct${sev}`;
        const pct = json[pctKey] || 0;
        setText(`#pct${sev}`, `${pct}%`);
        setStyleWidth(`#bar${sev}`, `${pct}%`);
    });
}

function updateTopIpsTable(topIps) {
    if (!topIps) return;
    const body = document.getElementById("topIpBody");
    if (!body) return;

    body.innerHTML = "";
    topIps.forEach(ip => {
        const tr = document.createElement("tr");
        tr.innerHTML = `<td>${escapeHtml(ip.address)}</td><td>${escapeHtml(String(ip.count))}</td>`;
        body.appendChild(tr);
    });
}

function updateAlertsTable(alerts) {
    if (!alerts) return;
    const body = document.getElementById("alertsBody");
    if (!body) return;

    body.innerHTML = "";
    alerts.forEach(a => {
        const tr = document.createElement("tr");
        const severity = (a.severity || 'low').toLowerCase();
        tr.innerHTML = `
            <td>${escapeHtml(a.time || '-')}</td>
            <td>${escapeHtml(a.type || '-')}</td>
            <td>${escapeHtml(a.sourceIp || '-')}</td>
            <td><span class="sev sev-${severity}">${escapeHtml(a.severity || '-')}</span></td>
        `;
        body.appendChild(tr);
    });
}

function updateDevicesTable(devices) {
    if (!devices) return;
    const body = document.getElementById("devicesBody");
    if (!body) return;

    body.innerHTML = "";
    devices.forEach(d => {
        const tr = document.createElement("tr");
        const statusClass = d.status === 'Online' ? 'online' : 'offline';
        tr.innerHTML = `
            <td>${escapeHtml(d.name || '-')}</td>
            <td><span class="status-badge ${statusClass}">${escapeHtml(d.status || '-')}</span></td>
            <td>${escapeHtml(d.lastSeen || '-')}</td>
        `;
        body.appendChild(tr);
    });
}

/* ========================================
   Load Initial Logs
   ======================================== */
function loadInitialLogs() {
    // Prevent duplicate loading
    if (isInitialLoadDone) return;
    
    // Check if Thymeleaf already rendered logs in the table
    const tbody = document.getElementById("realTimeLogs");
    const existingRows = tbody ? tbody.querySelectorAll('tr:not(.empty-row)') : [];
    
    if (existingRows.length > 0) {
        // Logs already rendered by Thymeleaf - extract them into allLogs array
        allLogs = [];
        logKeys.clear();
        existingRows.forEach(row => {
            const cells = row.querySelectorAll('td');
            if (cells.length >= 6) {
                const entry = {
                    // Try to read a data-id attribute if Thymeleaf rendered it
                    id: row.dataset && row.dataset.id ? row.dataset.id : null,
                    time: cells[0].textContent.trim(),
                    src: cells[1].textContent.trim(),
                    dst: cells[2].textContent.trim(),
                    port: cells[3].textContent.trim(),
                    action: cells[4].textContent.trim(),
                    severity: cells[5].textContent.trim()
                };
                allLogs.push(entry);
                try { logKeys.add(getLogKey(entry)); } catch(e){}
            }
        });
        console.log(`✔ Extracted ${allLogs.length} logs from Thymeleaf-rendered table`);
        isInitialLoadDone = true;
        updatePaginationInfo(allLogs.length);
        return;
    }
    
    // Check if Thymeleaf injected initial logs via JavaScript variable
    if (typeof initialLogs !== 'undefined' && Array.isArray(initialLogs) && initialLogs.length > 0) {
        // Transform logs to match expected format
        allLogs = [];
        logKeys.clear();
        initialLogs.forEach(log => {
            const mapped = {
                id: log.id || log.uuid || log._id || null,
                time: log.time ? formatTimestamp(log.time) : '-',
                src: log.srcIP || log.src || '-',
                dst: log.dstIP || log.dst || '-',
                port: log.port || '-',
                action: log.action || '-',
                severity: log.severity || 'Low'
            };
            allLogs.push(mapped);
            try { logKeys.add(getLogKey(mapped)); } catch(e){}
        });
        console.log(`✔ Loaded ${allLogs.length} initial logs from Thymeleaf variable`);
        isInitialLoadDone = true;
        renderLogsTable();
        return;
    }
    
    // Fetch from API if no initial data
    console.log("No initial logs found, fetching from API...");
    fetchLogsFromApi();
}

async function fetchLogsFromApi() {
    try {
        const res = await fetch("/api/logs/latest?limit=100");
        if (!res.ok) {
            // Try alternative endpoint
            const summaryRes = await fetch("/api/dashboard/summary");
            if (summaryRes.ok) {
                const data = await summaryRes.json();
                if (data.logs && Array.isArray(data.logs)) {
                    allLogs = data.logs.map(log => ({
                        time: log.time ? formatTimestamp(log.time) : '-',
                        src: log.srcIP || log.src || '-',
                        dst: log.dstIP || log.dst || '-',
                        port: log.port || '-',
                        action: log.action || '-',
                        severity: log.severity || 'Low'
                    }));
                    logKeys.clear();
                    allLogs.forEach(l => { try { logKeys.add(getLogKey(l)); } catch(e){} });
                    console.log(`✔ Loaded ${allLogs.length} logs from API summary`);
                    renderLogsTable();
                }
            }
            return;
        }
        
        const logs = await res.json();
        if (Array.isArray(logs)) {
            allLogs = logs.map(log => ({
                id: log.id || log.uuid || log._id || null,
                time: log.time ? formatTimestamp(log.time) : '-',
                src: log.srcIP || log.src || '-',
                dst: log.dstIP || log.dst || '-',
                port: log.port || '-',
                action: log.action || '-',
                severity: log.severity || 'Low'
            }));
            logKeys.clear();
            allLogs.forEach(l => { try { logKeys.add(getLogKey(l)); } catch(e){} });
            console.log(`✔ Loaded ${allLogs.length} logs from API`);
            renderLogsTable();
        }
    } catch (err) {
        console.error("Error fetching initial logs:", err);
    }
}

/* ========================================
   Filter & Search Handlers
   ======================================== */
function handleGlobalSearch(e) {
    const term = (e.target.value || '').trim().toLowerCase();
    if (!term) {
        // Si vide, montrer tous les logs
        renderLogsTable();
        return;
    }
    
    // Filtrer les logs en mémoire
    const filteredLogs = allLogs.filter(log => {
        const text = `${log.time} ${log.src} ${log.dst} ${log.port} ${log.action} ${log.severity}`.toLowerCase();
        return text.includes(term);
    });
    
    renderFilteredLogs(filteredLogs);
}

async function applyLogFilters() {
    const ipFilter = document.getElementById('searchIp')?.value.trim() || '';
    const deviceFilter = document.getElementById('searchDevice')?.value.trim() || '';
    const severityFilter = document.getElementById('severityFilter')?.value || '';
    const fromDate = document.getElementById('fromDate')?.value || '';
    const toDate = document.getElementById('toDate')?.value || '';

    // Si aucun filtre n'est défini, montrer tous les logs
    if (!ipFilter && !deviceFilter && !severityFilter && !fromDate && !toDate) {
        renderLogsTable();
        return;
    }

    // Construire les paramètres de requête
    const params = new URLSearchParams();
    if (ipFilter) params.append('ip', ipFilter);
    if (deviceFilter) params.append('device', deviceFilter);
    if (severityFilter) params.append('severity', severityFilter);
    if (fromDate) params.append('fromDate', fromDate);
    if (toDate) params.append('toDate', toDate);
    params.append('limit', '100');

    try {
        console.log('Applying filters:', { ipFilter, deviceFilter, severityFilter, fromDate, toDate });
        
        const res = await fetch(`/api/dashboard/logs/filter?${params.toString()}`);
        if (!res.ok) {
            console.error(`Filter API error: HTTP ${res.status}`);
            // Fallback: filtrer côté client
            applyClientSideFilters(ipFilter, deviceFilter, severityFilter, fromDate, toDate);
            return;
        }

        const logs = await res.json();
        console.log(`✔ Filtered logs received: ${logs.length}`);
        
        // Transformer et afficher les logs filtrés
        const filteredLogs = logs.map(log => ({
            id: log.id || null,
            time: log.time ? formatTimestamp(log.time) : '-',
            src: log.srcIP || log.src || '-',
            dst: log.dstIP || log.dst || '-',
            port: log.port || '-',
            action: log.action || '-',
            severity: log.severity || 'Low'
        }));

        renderFilteredLogs(filteredLogs);
    } catch (err) {
        console.error("Error applying filters:", err);
        // Fallback: filtrer côté client
        applyClientSideFilters(ipFilter, deviceFilter, severityFilter, fromDate, toDate);
    }
}

function applyClientSideFilters(ipFilter, deviceFilter, severityFilter, fromDate, toDate) {
    const ipLower = ipFilter.toLowerCase();
    const deviceLower = deviceFilter.toLowerCase();
    const severityLower = severityFilter.toLowerCase();
    
    const filteredLogs = allLogs.filter(log => {
        // Filtre IP
        if (ipFilter) {
            const srcMatch = (log.src || '').toLowerCase().includes(ipLower);
            const dstMatch = (log.dst || '').toLowerCase().includes(ipLower);
            if (!srcMatch && !dstMatch) return false;
        }
        
        // Filtre Device (non disponible côté client, ignorer)
        
        // Filtre Severity
        if (severityFilter) {
            const sevMatch = (log.severity || '').toLowerCase().includes(severityLower);
            if (!sevMatch) return false;
        }
        
        // Filtres de date ne sont pas facilement applicables côté client sans parsing
        
        return true;
    });
    
    renderFilteredLogs(filteredLogs);
}

function renderFilteredLogs(filteredLogs) {
    const tbody = document.getElementById("realTimeLogs");
    if (!tbody) return;

    // Paginer les résultats filtrés
    const start = (currentPage - 1) * pageSize;
    const end = start + pageSize;
    const paginatedLogs = filteredLogs.slice(start, end);

    // Vider et rendre
    tbody.innerHTML = '';
    
    if (paginatedLogs.length === 0) {
        tbody.innerHTML = `
            <tr class="empty-row">
                <td colspan="6" style="text-align:center;color:var(--muted);padding:20px;">
                    Aucun log ne correspond aux filtres.
                </td>
            </tr>
        `;
        updatePaginationInfo(0);
        return;
    }
    
    paginatedLogs.forEach((log, index) => {
        const tr = document.createElement("tr");
        const severity = (log.severity || 'low').toLowerCase();
        tr.innerHTML = `
            <td>${escapeHtml(log.time || '-')}</td>
            <td>${escapeHtml(log.src || log.srcIP || '-')}</td>
            <td>${escapeHtml(log.dst || log.dstIP || '-')}</td>
            <td>${escapeHtml(log.port || '-')}</td>
            <td>${escapeHtml(log.action || '-')}</td>
            <td><span class="sev sev-${severity}">${escapeHtml(log.severity || '-')}</span></td>
        `;
        tbody.appendChild(tr);
    });

    updatePaginationInfo(filteredLogs.length);
}

function resetAllFilters() {
    const inputs = ['searchIp', 'searchDevice', 'fromDate', 'toDate', 'globalSearch'];
    inputs.forEach(id => {
        const el = document.getElementById(id);
        if (el) el.value = '';
    });

    const severityFilter = document.getElementById('severityFilter');
    if (severityFilter) severityFilter.value = '';

    const rangeSelect = document.getElementById('rangeSelect');
    if (rangeSelect) {
        rangeSelect.value = '24';
        // Recharger le graphique avec 24h
        fetchChartData(24);
    }

    // Réinitialiser la page courante
    currentPage = 1;
    
    // Afficher tous les logs
    renderLogsTable();

    // Réinitialiser le sous-titre du graphique
    const subtitle = document.getElementById('chartSubtitle');
    if (subtitle) subtitle.textContent = 'Dernier jour (24h)';
    
    console.log('✔ Filters reset');
}

/* ========================================
   Export
   ======================================== */
function exportToCSV() {
    const table = document.getElementById('logsTable');
    if (!table) return;

    let csv = [];
    const headers = [];
    table.querySelectorAll('thead th').forEach(th => {
        headers.push(th.textContent.replace(/[▲▼]/g, '').trim());
    });
    csv.push(headers.join(','));

    table.querySelectorAll('tbody tr').forEach(row => {
        if (row.style.display === 'none') return;
        const rowData = [];
        row.querySelectorAll('td').forEach(td => {
            let text = td.textContent.trim();
            if (text.includes(',') || text.includes('"')) {
                text = '"' + text.replace(/"/g, '""') + '"';
            }
            rowData.push(text);
        });
        csv.push(rowData.join(','));
    });

    const blob = new Blob([csv.join('\n')], { type: 'text/csv;charset=utf-8;' });
    const link = document.createElement('a');
    link.href = URL.createObjectURL(blob);
    link.download = `siem_logs_${new Date().toISOString().slice(0,10)}.csv`;
    link.click();
    URL.revokeObjectURL(link.href);
}

/* ========================================
   Other Handlers
   ======================================== */
async function handleManualRefresh() {
    const refreshText = document.getElementById('refreshText');
    const refreshSpinner = document.getElementById('refreshSpinner');
    
    if (refreshText) refreshText.style.display = 'none';
    if (refreshSpinner) refreshSpinner.style.display = 'inline-block';

    try {
        await fetchAndUpdateDashboard();
        await fetchLogsFromApi();
    } finally {
        if (refreshText) refreshText.style.display = 'inline';
        if (refreshSpinner) refreshSpinner.style.display = 'none';
    }
}

async function handleRangeChange(e) {
    const range = e.target.value;
    const subtitle = document.getElementById('chartSubtitle');
    
    const rangeLabels = {
        '24': 'Dernier jour (24h)',
        '48': 'Dernières 48h',
        '168': 'Dernière semaine (7 jours)'
    };
    
    if (subtitle) {
        subtitle.textContent = rangeLabels[range] || 'Dernier jour (24h)';
    }

    await fetchChartData(range);
}

async function fetchChartData(hours) {
    try {
        console.log(`Fetching chart data for ${hours} hours...`);
        const res = await fetch(`/api/dashboard/logs-by-hour?hours=${hours}`);
        if (!res.ok) {
            console.error(`Failed to fetch chart data: HTTP ${res.status}`);
            return;
        }
        
        const data = await res.json();
        console.log('Chart data received:', data);
        
        if (chartHour && data.labels && data.values) {
            chartHour.data.labels = data.labels;
            chartHour.data.datasets[0].data = data.values;
            chartHour.update();
            console.log('Chart updated successfully');
        }
    } catch (err) {
        console.error("Error fetching chart data:", err);
    }
}

/* ========================================
   Utility Functions
   ======================================== */
function setText(selector, text) {
    const el = document.querySelector(selector);
    if (el) el.textContent = text;
}

function setStyleWidth(selector, width) {
    const el = document.querySelector(selector);
    if (el) el.style.width = width;
}

function escapeHtml(text) {
    if (text === null || text === undefined) return '';
    const div = document.createElement('div');
    div.textContent = text;
    return div.innerHTML;
}

function debounce(func, wait) {
    let timeout;
    return function executedFunction(...args) {
        const later = () => {
            clearTimeout(timeout);
            func(...args);
        };
        clearTimeout(timeout);
        timeout = setTimeout(later, wait);
    };
}

/* ========================================
   Performance Metrics - Traitement des Logs
   ======================================== */
let chartThroughput = null;
let chartProcessingTime = null;
let perfRefreshInterval = null;

/**
 * Initialise les graphiques de performance
 */
function initPerformanceCharts() {
    const ctxThroughput = document.getElementById('chartThroughput');
    const ctxProcessingTime = document.getElementById('chartProcessingTime');

    if (!ctxThroughput || !ctxProcessingTime) {
        console.log('Performance charts elements not found');
        return;
    }

    // Graphique de débit (logs/minute)
    chartThroughput = new Chart(ctxThroughput, {
        type: 'line',
        data: {
            labels: [],
            datasets: [{
                label: 'Logs/minute',
                data: [],
                borderColor: '#3b82f6',
                backgroundColor: 'rgba(59, 130, 246, 0.1)',
                fill: true,
                tension: 0.4,
                pointRadius: 2,
                pointHoverRadius: 5
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            plugins: {
                legend: { display: false }
            },
            scales: {
                x: {
                    grid: { display: false },
                    ticks: { maxTicksLimit: 10 }
                },
                y: {
                    beginAtZero: true,
                    grid: { color: 'rgba(0,0,0,0.05)' }
                }
            }
        }
    });

    // Graphique de temps de traitement
    chartProcessingTime = new Chart(ctxProcessingTime, {
        type: 'line',
        data: {
            labels: [],
            datasets: [{
                label: 'Temps moyen (ms)',
                data: [],
                borderColor: '#10b981',
                backgroundColor: 'rgba(16, 185, 129, 0.1)',
                fill: true,
                tension: 0.4,
                pointRadius: 2,
                pointHoverRadius: 5
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            plugins: {
                legend: { display: false }
            },
            scales: {
                x: {
                    grid: { display: false },
                    ticks: { maxTicksLimit: 10 }
                },
                y: {
                    beginAtZero: true,
                    grid: { color: 'rgba(0,0,0,0.05)' }
                }
            }
        }
    });

    // Charger les données initiales
    fetchPerformanceMetrics();

    // Ajouter les event listeners
    initPerformanceEventListeners();

    // Auto-refresh toutes les 30 secondes
    perfRefreshInterval = setInterval(fetchPerformanceMetrics, 30000);
}

/**
 * Récupère et affiche les métriques de performance actuelles
 */
async function fetchPerformanceMetrics() {
    try {
        // Récupérer les métriques actuelles
        const currentRes = await fetch('/api/performance/current');
        if (currentRes.ok) {
            const metrics = await currentRes.json();
            updatePerformanceKPIs(metrics);
        }

        // Récupérer l'historique
        const rangeSelect = document.getElementById('perfRangeSelect');
        const minutes = rangeSelect ? parseInt(rangeSelect.value) : 30;
        
        const historyRes = await fetch(`/api/performance/history?minutes=${minutes}`);
        if (historyRes.ok) {
            const history = await historyRes.json();
            updatePerformanceCharts(history);
        }
    } catch (err) {
        console.error('Error fetching performance metrics:', err);
    }
}

/**
 * Met à jour les KPIs de performance
 */
function updatePerformanceKPIs(metrics) {
    const totalEl = document.getElementById('perf-total');
    const throughputEl = document.getElementById('perf-throughput');
    const avgTimeEl = document.getElementById('perf-avg-time');
    const errorRateEl = document.getElementById('perf-error-rate');
    const p50El = document.getElementById('perf-p50');
    const p95El = document.getElementById('perf-p95');
    const p99El = document.getElementById('perf-p99');

    if (totalEl) totalEl.textContent = formatNumber(metrics.totalLogsProcessed || 0);
    if (throughputEl) throughputEl.textContent = (metrics.throughputPerSecond || 0).toFixed(2);
    if (avgTimeEl) avgTimeEl.textContent = (metrics.avgProcessingTimeMs || 0).toFixed(2);
    if (errorRateEl) errorRateEl.textContent = (metrics.errorRatePercent || 0).toFixed(2) + '%';
    if (p50El) p50El.textContent = (metrics.p50ProcessingTimeMs || 0).toFixed(2);
    if (p95El) p95El.textContent = (metrics.p95ProcessingTimeMs || 0).toFixed(2);
    if (p99El) p99El.textContent = (metrics.p99ProcessingTimeMs || 0).toFixed(2);
}

/**
 * Met à jour les graphiques de performance avec l'historique
 */
function updatePerformanceCharts(history) {
    if (!history || !history.labels) return;

    if (chartThroughput) {
        chartThroughput.data.labels = history.labels;
        chartThroughput.data.datasets[0].data = history.logsProcessed || [];
        chartThroughput.update('none');
    }

    if (chartProcessingTime) {
        chartProcessingTime.data.labels = history.labels;
        chartProcessingTime.data.datasets[0].data = history.avgProcessingTimeMs || [];
        chartProcessingTime.update('none');
    }
}

/**
 * Initialise les event listeners pour la section performance
 */
function initPerformanceEventListeners() {
    const refreshBtn = document.getElementById('refreshPerf');
    if (refreshBtn) {
        refreshBtn.addEventListener('click', fetchPerformanceMetrics);
    }

    const rangeSelect = document.getElementById('perfRangeSelect');
    if (rangeSelect) {
        rangeSelect.addEventListener('change', fetchPerformanceMetrics);
    }
}

/**
 * Formate un nombre avec des séparateurs de milliers
 */
function formatNumber(num) {
    if (num === null || num === undefined) return '0';
    return num.toString().replace(/\B(?=(\d{3})+(?!\d))/g, ' ');
}

// Initialiser les graphiques de performance après le chargement du DOM
document.addEventListener("DOMContentLoaded", () => {
    // Initialisation différée pour s'assurer que les autres éléments sont chargés
    setTimeout(initPerformanceCharts, 500);
});
