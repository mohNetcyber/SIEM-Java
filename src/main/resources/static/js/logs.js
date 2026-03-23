/* --------------------------
   Logs page functionality
   Fetches data from database API
   -------------------------- */

let allLogs = [];
let filteredLogs = [];
let sortState = { key: 'time', dir: 'desc' };
let currentPage = 0;
let totalPages = 0;
let totalElements = 0;
let selectedLogIds = new Set();
let autoRefreshInterval;
let currentFilters = {};

// API Base URL
const API_BASE = '/api/logs';

// Initialize logs page
async function initLogs() {
    console.log('Initializing logs page...');
    await loadStats();
    await loadLogs();
    setupEventListeners();
    startAutoRefresh();
    
    // Ne pas définir de dates par défaut pour permettre d'afficher tous les logs
    // Les utilisateurs peuvent définir les dates manuellement si nécessaire
    console.log('✔ Logs page initialized');
}

// Load statistics from API
async function loadStats() {
    try {
        const response = await fetch(API_BASE + '/stats');
        if (!response.ok) throw new Error('Failed to load stats');
        const stats = await response.json();
        updateStatsDisplay(stats);
    } catch (error) {
        console.error('Error loading stats:', error);
    }
}

// Update statistics display
function updateStatsDisplay(stats) {
    const totalLogsEl = document.getElementById('totalLogs');
    const blockedLogsEl = document.getElementById('blockedLogs');
    const uniqueIpsEl = document.getElementById('uniqueIps');
    const alertRateEl = document.getElementById('alertRate');
    const logsGrowthEl = document.getElementById('logsGrowth');
    
    if (totalLogsEl) totalLogsEl.textContent = (stats.totalLogs || 0).toLocaleString();
    if (blockedLogsEl) blockedLogsEl.textContent = (stats.blockedLogs || 0).toLocaleString();
    if (uniqueIpsEl) uniqueIpsEl.textContent = (stats.uniqueIps || 0).toLocaleString();
    if (alertRateEl) alertRateEl.textContent = (stats.alertRate || 0) + '%';
    if (logsGrowthEl) logsGrowthEl.textContent = '+' + (stats.logsToday || 0).toLocaleString() + " aujourd'hui";
}

// Load logs from API with filters
async function loadLogs() {
    try {
        const params = buildFilterParams();
        const response = await fetch(API_BASE + '/search?' + params);
        if (!response.ok) throw new Error('Failed to load logs');
        
        const pageData = await response.json();
        
        // Handle Spring Page response
        filteredLogs = pageData.content || [];
        totalPages = pageData.totalPages || 1;
        totalElements = pageData.totalElements || 0;
        currentPage = pageData.number || 0;
        
        renderLogsTable();
    } catch (error) {
        console.error('Error loading logs:', error);
        document.getElementById('resultsCount').textContent = 'Erreur de chargement des logs';
    }
}

// Build filter parameters for API call
function buildFilterParams() {
    const params = new URLSearchParams();
    
    const srcIp = document.getElementById('filterSrcIp')?.value.trim() || '';
    const dstIp = document.getElementById('filterDstIp')?.value.trim() || '';
    const port = document.getElementById('filterPort')?.value.trim() || '';
    const action = document.getElementById('filterAction')?.value || '';
    const severity = document.getElementById('filterSeverity')?.value || '';
    const device = document.getElementById('filterDevice')?.value.trim() || '';
    const startDate = document.getElementById('filterStartDate')?.value || '';
    const endDate = document.getElementById('filterEndDate')?.value || '';
    const pageSize = document.getElementById('pageSize')?.value || 50;
    
    // N'ajouter que les paramètres non vides
    if (srcIp) params.append('srcIp', srcIp);
    if (dstIp) params.append('dstIp', dstIp);
    if (port) params.append('port', port);
    if (action) params.append('action', action);
    if (severity) params.append('severity', severity);
    if (device) params.append('device', device);
    if (startDate) params.append('from', startDate);
    if (endDate) params.append('to', endDate);
    
    params.append('page', currentPage);
    params.append('size', pageSize);
    
    currentFilters = { srcIp, dstIp, port, action, severity, device, startDate, endDate };
    
    console.log('Filter params:', params.toString());
    console.log('Current filters:', currentFilters);
    
    return params.toString();
}

// Apply all filters
async function applyAllFilters() {
    console.log('Applying filters...');
    currentPage = 0;
    await loadLogs();
    await loadStats();
}

// Format date for display
function formatDate(dateString) {
    if (!dateString) return '-';
    const date = new Date(dateString);
    return date.toLocaleString('fr-FR', {
        year: 'numeric',
        month: '2-digit',
        day: '2-digit',
        hour: '2-digit',
        minute: '2-digit',
        second: '2-digit'
    });
}

// Get severity color class
function getSeverityColor(severity) {
    switch (severity?.toUpperCase()) {
        case 'HIGH':
        case 'CRITICAL':
            return 'b-high';
        case 'MEDIUM':
            return 'b-med';
        case 'LOW':
            return 'b-low';
        default:
            return 'b-low';
    }
}

// Export to CSV - Format propre pour Excel
function exportToCSV(data, filename) {
    if (!data || data.length === 0) {
        alert('Aucune donnée à exporter');
        return;
    }
    
    // Headers avec noms clairs
    const headers = ['ID', 'Date', 'Heure', 'IP Source', 'IP Destination', 'Port', 'Action', 'Severite', 'Peripherique', 'Type'];
    
    // Utiliser point-virgule comme séparateur (meilleur pour Excel français)
    const separator = ';';
    
    // Fonction pour formater la date pour Excel (sans caractères spéciaux)
    function formatDateForExcel(dateString) {
        if (!dateString || dateString === '-') return '';
        
        try {
            const date = new Date(dateString);
            if (isNaN(date.getTime())) {
                // Si c'est déjà une chaîne formatée, essayer de la nettoyer
                return String(dateString).replace(/[^\d\/\-\s:]/g, '').trim();
            }
            
            // Format: DD/MM/YYYY
            const day = String(date.getDate()).padStart(2, '0');
            const month = String(date.getMonth() + 1).padStart(2, '0');
            const year = date.getFullYear();
            return `${day}/${month}/${year}`;
        } catch (e) {
            return '';
        }
    }
    
    // Fonction pour formater l'heure pour Excel
    function formatTimeForExcel(dateString) {
        if (!dateString || dateString === '-') return '';
        
        try {
            const date = new Date(dateString);
            if (isNaN(date.getTime())) {
                // Extraire l'heure d'une chaîne formatée
                const timeMatch = String(dateString).match(/(\d{2}):(\d{2}):(\d{2})/);
                if (timeMatch) {
                    return `${timeMatch[1]}:${timeMatch[2]}:${timeMatch[3]}`;
                }
                return '';
            }
            
            // Format: HH:MM:SS
            const hours = String(date.getHours()).padStart(2, '0');
            const minutes = String(date.getMinutes()).padStart(2, '0');
            const seconds = String(date.getSeconds()).padStart(2, '0');
            return `${hours}:${minutes}:${seconds}`;
        } catch (e) {
            return '';
        }
    }
    
    // Fonction pour nettoyer et formater les valeurs
    function cleanValue(value) {
        if (value === null || value === undefined) return '';
        let str = String(value).trim();
        // Supprimer les caractères spéciaux problématiques
        str = str.replace(/[\r\n]/g, ' ');
        // Échapper les guillemets doubles
        str = str.replace(/"/g, '""');
        // Entourer de guillemets si contient le séparateur ou des guillemets
        if (str.includes(separator) || str.includes('"')) {
            str = '"' + str + '"';
        }
        return str;
    }
    
    // Construire le contenu CSV
    const rows = data.map(function(log) {
        const srcIp = log.src || log.srcIP || '';
        const dstIp = log.dst || log.dstIP || '';
        const deviceName = log.device?.name || '';
        const logType = getLogType(log);
        const dateVal = formatDateForExcel(log.time);
        const timeVal = formatTimeForExcel(log.time);
        
        return [
            cleanValue(log.id),
            cleanValue(dateVal),
            cleanValue(timeVal),
            cleanValue(srcIp),
            cleanValue(dstIp),
            cleanValue(log.port),
            cleanValue(log.action),
            cleanValue(log.severity),
            cleanValue(deviceName),
            cleanValue(logType)
        ].join(separator);
    });
    
    // Ajouter BOM UTF-8 pour que Excel reconnaisse l'encodage
    const BOM = '\uFEFF';
    const csvContent = BOM + headers.join(separator) + '\n' + rows.join('\n');
    
    const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' });
    const link = document.createElement('a');
    link.href = URL.createObjectURL(blob);
    link.download = filename;
    link.click();
    URL.revokeObjectURL(link.href);
}

// Render pagination
function renderPagination() {
    const pagination = document.getElementById('pagination');
    if (!pagination) return;
    
    let html = '';
    const prevDisabled = currentPage === 0;
    html += '<button class="pill' + (prevDisabled ? ' disabled' : '') + '" onclick="goToPage(' + (currentPage - 1) + ')"' + (prevDisabled ? ' disabled' : '') + '>← Précédent</button>';
    
    const maxVisible = 5;
    let startPage = Math.max(0, currentPage - Math.floor(maxVisible / 2));
    let endPage = Math.min(totalPages - 1, startPage + maxVisible - 1);
    
    if (endPage - startPage + 1 < maxVisible) {
        startPage = Math.max(0, endPage - maxVisible + 1);
    }
    
    if (startPage > 0) {
        html += '<button class="pill" onclick="goToPage(0)">1</button>';
        if (startPage > 1) html += '<span class="pagination-ellipsis">...</span>';
    }
    
    for (let i = startPage; i <= endPage; i++) {
        html += '<button class="pill' + (i === currentPage ? ' active' : '') + '" onclick="goToPage(' + i + ')">' + (i + 1) + '</button>';
    }
    
    if (endPage < totalPages - 1) {
        if (endPage < totalPages - 2) html += '<span class="pagination-ellipsis">...</span>';
        html += '<button class="pill" onclick="goToPage(' + (totalPages - 1) + ')">' + totalPages + '</button>';
    }
    
    const nextDisabled = currentPage >= totalPages - 1;
    html += '<button class="pill' + (nextDisabled ? ' disabled' : '') + '" onclick="goToPage(' + (currentPage + 1) + ')"' + (nextDisabled ? ' disabled' : '') + '>Suivant →</button>';
    
    pagination.innerHTML = html;
}

// Go to page
async function goToPage(page) {
    if (page < 0 || page >= totalPages) return;
    currentPage = page;
    await loadLogs();
}

// Render logs table
function renderLogsTable() {
    const logsBody = document.getElementById('logsBody');
    if (!logsBody) return;
    
    logsBody.innerHTML = '';
    
    if (filteredLogs.length === 0) {
        logsBody.innerHTML = '<tr><td colspan="9" style="text-align: center; padding: 20px;">Aucun log trouvé</td></tr>';
        document.getElementById('resultsCount').textContent = '0 logs trouvés';
        renderPagination();
        return;
    }
    
    filteredLogs.forEach(function(log) {
        const tr = document.createElement('tr');
        const isSelected = selectedLogIds.has(log.id);
        const severity = log.severity || 'LOW';
        const action = log.action || '';
        const deviceName = log.device?.name || '-';
        const srcIp = log.src || log.srcIP || '-';
        const dstIp = log.dst || log.dstIP || '-';
        
        const severityBadge = '<span class="badge ' + getSeverityColor(severity) + '">' + severity + '</span>';
        const actionClass = action === 'ALLOW' ? 'b-low' : action === 'DENY' ? 'b-med' : 'b-high';
        const actionBadge = '<span class="badge ' + actionClass + '">' + action + '</span>';
        
        tr.innerHTML = 
            '<td>' + formatDate(log.time) + '</td>' +
            '<td><span class="ip-link clickable" data-ip="' + srcIp + '">' + srcIp + '</span></td>' +
            '<td>' + dstIp + '</td>' +
            '<td>' + (log.port || '-') + '</td>' +
            '<td>' + actionBadge + '</td>' +
            '<td>' + severityBadge + '</td>' +
            '<td>' + deviceName + '</td>' +
            '<td>' + getLogType(log) + '</td>' +
            '<td>' +
                '<button class="pill small view-log" data-id="' + log.id + '">👁️</button>' +
                '<button class="pill small select-log" data-id="' + log.id + '">' + (isSelected ? '✓' : '☐') + '</button>' +
            '</td>';
        
        if (isSelected) tr.style.backgroundColor = 'rgba(37, 99, 235, 0.05)';
        logsBody.appendChild(tr);
    });
    
    document.getElementById('resultsCount').textContent = totalElements.toLocaleString() + ' logs trouvés (page ' + (currentPage + 1) + '/' + totalPages + ')';
    
    logsBody.querySelectorAll('.view-log').forEach(function(btn) {
        btn.addEventListener('click', function() { showLogDetails(parseInt(btn.dataset.id)); });
    });
    
    logsBody.querySelectorAll('.select-log').forEach(function(btn) {
        btn.addEventListener('click', function() { toggleLogSelection(parseInt(btn.dataset.id)); });
    });
    
    logsBody.querySelectorAll('.ip-link').forEach(function(el) {
        el.addEventListener('click', function(e) {
            e.stopPropagation();
            document.getElementById('filterSrcIp').value = el.dataset.ip;
            applyAllFilters();
        });
    });
    
    renderPagination();
    updateSelectedCount();
}

// Get log type based on port or action
function getLogType(log) {
    const port = log.port;
    const action = log.action?.toUpperCase();
    
    if (action === 'DROP' || action === 'DENY' || action === 'BLOCK') return 'FIREWALL';
    if ([22, 3389, 445].includes(port)) return 'AUTH';
    if ([80, 443, 8080].includes(port)) return 'WEB';
    if ([53].includes(port)) return 'DNS';
    if ([25, 110, 143, 993, 995].includes(port)) return 'MAIL';
    return 'NETWORK';
}

// Show log details
async function showLogDetails(logId) {
    try {
        const response = await fetch(API_BASE + '/' + logId);
        if (!response.ok) throw new Error('Log not found');
        const log = await response.json();
        
        const modal = document.getElementById('logDetailsModal');
        const title = document.getElementById('logDetailsTitle');
        const content = document.getElementById('logDetailsContent');
        
        const srcIp = log.src || log.srcIP || '-';
        const dstIp = log.dst || log.dstIP || '-';
        const deviceName = log.device?.name || '-';
        
        title.textContent = 'Log #' + log.id + ' - ' + srcIp + ' → ' + dstIp;
        
        content.innerHTML = 
            '<div style="display: grid; grid-template-columns: 1fr 1fr; gap: 20px;">' +
                '<div><h4>Informations de Base</h4>' +
                    '<table style="font-size: 13px; width: 100%;">' +
                        '<tr><td><strong>ID:</strong></td><td>' + log.id + '</td></tr>' +
                        '<tr><td><strong>Date/Heure:</strong></td><td>' + formatDate(log.time) + '</td></tr>' +
                        '<tr><td><strong>IP Source:</strong></td><td>' + srcIp + '</td></tr>' +
                        '<tr><td><strong>IP Destination:</strong></td><td>' + dstIp + '</td></tr>' +
                        '<tr><td><strong>Port:</strong></td><td>' + (log.port || '-') + '</td></tr>' +
                        '<tr><td><strong>Action:</strong></td><td><span class="badge ' + (log.action === 'ALLOW' ? 'b-low' : 'b-med') + '">' + (log.action || '-') + '</span></td></tr>' +
                    '</table></div>' +
                '<div><h4>Contexte</h4>' +
                    '<table style="font-size: 13px; width: 100%;">' +
                        '<tr><td><strong>Sévérité:</strong></td><td><span class="badge ' + getSeverityColor(log.severity) + '">' + (log.severity || '-') + '</span></td></tr>' +
                        '<tr><td><strong>Périphérique:</strong></td><td>' + deviceName + '</td></tr>' +
                        '<tr><td><strong>Type:</strong></td><td>' + getLogType(log) + '</td></tr>' +
                    '</table></div>' +
            '</div>';
        
        modal.style.display = 'block';
        modal.dataset.currentLogId = log.id;
        modal.dataset.currentLogSrc = srcIp;
    } catch (error) {
        console.error('Error loading log details:', error);
        alert('Erreur lors du chargement des détails du log');
    }
}

function closeLogDetails() { document.getElementById('logDetailsModal').style.display = 'none'; }

function toggleLogSelection(logId) {
    if (selectedLogIds.has(logId)) selectedLogIds.delete(logId);
    else selectedLogIds.add(logId);
    
    const btn = document.querySelector('.select-log[data-id="' + logId + '"]');
    if (btn) btn.innerHTML = selectedLogIds.has(logId) ? '✓' : '☐';
    const row = btn?.closest('tr');
    if (row) row.style.backgroundColor = selectedLogIds.has(logId) ? 'rgba(37, 99, 235, 0.05)' : '';
    updateSelectedCount();
}

function updateSelectedCount() {
    const count = selectedLogIds.size;
    document.getElementById('selectedCount').innerHTML = '<span class="small muted">' + count.toLocaleString() + ' logs sélectionnés</span>';
    const selectAll = document.getElementById('selectAllLogs');
    if (selectAll) {
        selectAll.checked = count > 0 && count === filteredLogs.length;
        selectAll.indeterminate = count > 0 && count < filteredLogs.length;
    }
}

function toggleSelectAllLogs() {
    if (document.getElementById('selectAllLogs').checked) {
        filteredLogs.forEach(function(log) { selectedLogIds.add(log.id); });
    } else { selectedLogIds.clear(); }
    renderLogsTable();
}

function exportSelectedLogs() {
    if (selectedLogIds.size === 0) { alert('Veuillez sélectionner au moins un log'); return; }
    const selectedLogs = filteredLogs.filter(function(log) { return selectedLogIds.has(log.id); });
    exportToCSV(selectedLogs, 'logs-selection-' + new Date().toISOString().slice(0, 10) + '.csv');
    showNotification(selectedLogs.length + ' logs exportés');
}

function applyQuickFilter(filterType) {
    document.getElementById('filterSrcIp').value = '';
    document.getElementById('filterDstIp').value = '';
    document.getElementById('filterPort').value = '';
    document.getElementById('filterAction').value = '';
    document.getElementById('filterSeverity').value = '';
    document.getElementById('filterDevice').value = '';
    
    const now = new Date();
    const yesterday = new Date(now); yesterday.setDate(yesterday.getDate() - 1);
    const weekAgo = new Date(now); weekAgo.setDate(weekAgo.getDate() - 7);
    
    switch(filterType) {
        case 'high': document.getElementById('filterSeverity').value = 'HIGH'; break;
        case 'ssh': document.getElementById('filterPort').value = '22'; break;
        case 'blocked': document.getElementById('filterAction').value = 'DENY'; break;
        case 'today': document.getElementById('filterStartDate').value = yesterday.toISOString().slice(0, 16); document.getElementById('filterEndDate').value = now.toISOString().slice(0, 16); break;
        case 'week': document.getElementById('filterStartDate').value = weekAgo.toISOString().slice(0, 16); document.getElementById('filterEndDate').value = now.toISOString().slice(0, 16); break;
        case 'internal': document.getElementById('filterSrcIp').value = '192.168.*'; break;
        case 'portscan': document.getElementById('filterAction').value = 'DROP'; break;
    }
    applyAllFilters();
}

function startAutoRefresh() {
    const cb = document.getElementById('autoRefresh');
    if (cb && cb.checked) {
        autoRefreshInterval = setInterval(async function() { await loadLogs(); await loadStats(); }, 10000);
    }
}

function stopAutoRefresh() { if (autoRefreshInterval) clearInterval(autoRefreshInterval); }

function setupEventListeners() {
    var el;
    el = document.getElementById('applyLogFilters'); if (el) el.addEventListener('click', applyAllFilters);
    el = document.getElementById('clearFilters'); if (el) el.addEventListener('click', function() {
        ['filterSrcIp','filterDstIp','filterPort','filterAction','filterSeverity','filterDevice','filterStartDate','filterEndDate'].forEach(function(id) { document.getElementById(id).value = ''; });
        applyAllFilters();
    });
    el = document.getElementById('saveFilter'); if (el) el.addEventListener('click', function() { alert('Sauvegarde - À implémenter'); });
    el = document.getElementById('exportFilteredLogs'); if (el) el.addEventListener('click', function() { exportToCSV(filteredLogs, 'logs-' + new Date().toISOString().slice(0, 10) + '.csv'); showNotification(filteredLogs.length + ' logs exportés'); });
    el = document.getElementById('refreshLogs'); if (el) el.addEventListener('click', async function() { await loadLogs(); await loadStats(); showNotification('Logs rafraîchis'); });
    document.querySelectorAll('.quick-filter').forEach(function(btn) { btn.addEventListener('click', function() { applyQuickFilter(btn.dataset.filter); }); });
    el = document.getElementById('pageSize'); if (el) el.addEventListener('change', function() { currentPage = 0; loadLogs(); });
    el = document.getElementById('closeLogDetails'); if (el) el.addEventListener('click', closeLogDetails);
    el = document.getElementById('selectAllLogs'); if (el) el.addEventListener('change', toggleSelectAllLogs);
    el = document.getElementById('bulkExport'); if (el) el.addEventListener('click', exportSelectedLogs);
    el = document.getElementById('bulkDelete'); if (el) el.addEventListener('click', function() { alert('Suppression non autorisée'); });
    el = document.getElementById('bulkTag'); if (el) el.addEventListener('click', function() { alert('Tagging - À implémenter'); });
    el = document.getElementById('bulkAnalyze'); if (el) el.addEventListener('click', function() { alert('Analyse - À implémenter'); });
    el = document.getElementById('autoRefresh'); if (el) el.addEventListener('change', function() { if (this.checked) startAutoRefresh(); else stopAutoRefresh(); });
    el = document.getElementById('globalSearch'); if (el) el.addEventListener('keyup', function(e) { if (e.key === 'Enter' && e.target.value.trim()) { document.getElementById('filterSrcIp').value = e.target.value.trim(); applyAllFilters(); } });
    el = document.getElementById('createAlertFromLog'); if (el) el.addEventListener('click', function() { alert('Création alerte - À implémenter'); });
    el = document.getElementById('blockIpFromLog'); if (el) el.addEventListener('click', function() { var m = document.getElementById('logDetailsModal'); var ip = m?.dataset.currentLogSrc; if (ip && confirm('Bloquer ' + ip + ' ?')) { alert('IP bloquée'); closeLogDetails(); } });
    el = document.getElementById('exportLogDetails'); if (el) el.addEventListener('click', function() { var m = document.getElementById('logDetailsModal'); var id = m?.dataset.currentLogId; var log = filteredLogs.find(function(l) { return l.id == id; }); if (log) exportToCSV([log], 'log-' + id + '.csv'); });
}

function showNotification(message) {
    var n = document.createElement('div');
    n.innerHTML = '<div style="background: var(--card); padding: 12px 20px; border-radius: 8px; box-shadow: var(--shadow-lg); border-left: 4px solid var(--primary);">' + message + '</div>';
    n.style.cssText = 'position: fixed; bottom: 20px; right: 20px; z-index: 9999;';
    document.body.appendChild(n);
    setTimeout(function() { n.remove(); }, 3000);
}

document.addEventListener('DOMContentLoaded', initLogs);
window.addEventListener('beforeunload', stopAutoRefresh);