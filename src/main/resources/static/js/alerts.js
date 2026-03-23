/* --------------------------
   Alerts page functionality
   Alerts are loaded from database only
   -------------------------- */

// Alerts data (loaded from database via API)
let allAlerts = [];
let currentAlerts = [];
let sortState = { key: 'time', dir: 'desc' };
let currentPage = 1;
let selectedAlert = null;
const currentUserName = (typeof currentUser !== 'undefined') ? currentUser : 'Hajar';

// API Base URL
const API_BASE = '/api/alerts';

// Map backend alert to frontend format
function mapAlert(alert) {
    return {
        id: alert.id,
        time: alert.time,
        type: alert.type || 'Unknown',
        severity: alert.severity || 'Medium',
        source: alert.sourceIp,
        description: alert.description || '',
        status: alert.status || 'Active',
        assigned: alert.assignedTo || 'Non assigné',
        acknowledged: alert.acknowledged
    };
}

// Initialize alerts page
function initAlerts() {
    setupEventListeners();
    // Always load alerts from database
    loadAlerts();
}

// Load alerts from backend API (database)
async function loadAlerts() {
    try {
        showLoadingState();
        const response = await fetch(API_BASE);
        if (response.ok) {
            const data = await response.json();
            allAlerts = data.map(mapAlert);
            currentAlerts = [...allAlerts];
            renderAlertsTable();
            updateSummary();
        } else {
            console.error('Failed to load alerts:', response.status);
            showEmptyState('Erreur lors du chargement des alertes');
        }
    } catch (error) {
        console.error('Error loading alerts:', error);
        showEmptyState('Erreur de connexion au serveur');
    }
}

// Show loading state
function showLoadingState() {
    const alertsBody = document.getElementById('alertsBody');
    if (alertsBody) {
        alertsBody.innerHTML = `
            <tr>
                <td colspan="8" style="text-align:center;padding:40px;color:var(--muted);">
                    <div class="spinner" style="margin:0 auto 10px;"></div>
                    Chargement des alertes depuis la base de données...
                </td>
            </tr>
        `;
    }
}

// Show empty state
function showEmptyState(message) {
    const alertsBody = document.getElementById('alertsBody');
    if (alertsBody) {
        alertsBody.innerHTML = `
            <tr class="empty-row">
                <td colspan="8" style="text-align:center;color:var(--muted);padding:40px;">
                    ${message || 'Aucune alerte dans la base de données. Générez des alertes à partir des logs.'}
                </td>
            </tr>
        `;
    }
}

// Update summary cards from API
async function updateSummary() {
    try {
        const response = await fetch(`${API_BASE}/stats?currentUser=${currentUserName}`);
        if (response.ok) {
            const stats = await response.json();
            document.getElementById('activeAlerts').textContent = stats.activeAlerts || 0;
            document.getElementById('criticalAlerts').textContent = stats.criticalAlerts || 0;
            document.getElementById('myAlerts').textContent = stats.myAlerts || 0;
        }
    } catch (error) {
        console.error('Error loading stats:', error);
    }
}

// Compare function for sorting
function compare(a, b, key, dir) {
    let va = a[key], vb = b[key];
    if (key === 'time') { va = new Date(va); vb = new Date(vb); }
    if (va < vb) return dir === 'asc' ? -1 : 1;
    if (va > vb) return dir === 'asc' ? 1 : -1;
    return 0;
}

// Apply filters
function applyFilters() {
    const severity = document.getElementById('severityFilter').value;
    const status = document.getElementById('statusFilter').value;
    const type = document.getElementById('typeFilter').value;
    
    currentAlerts = allAlerts.filter(alert => {
        if (severity && alert.severity.toUpperCase() !== severity.toUpperCase()) return false;
        if (status && alert.status !== status) return false;
        if (type && alert.type !== type) return false;
        return true;
    });
    
    currentPage = 1;
    renderAlertsTable();
}

// Render alerts table with pagination
function renderAlertsTable() {
    currentAlerts.sort((a, b) => compare(a, b, sortState.key, sortState.dir));
    const size = parseInt(document.getElementById('pageSize')?.value || 25, 10);
    const total = currentAlerts.length;
    const pages = Math.max(1, Math.ceil(total / size));
    
    if (currentPage > pages) currentPage = pages;
    const start = (currentPage - 1) * size;
    const slice = currentAlerts.slice(start, start + size);
    const alertsBody = document.getElementById('alertsBody');
    
    if (!alertsBody) return;
    
    if (slice.length === 0) {
        // Show different message for analysts
        if (!isUserAdmin()) {
            showEmptyState('Aucune alerte ne vous est assignée.');
        } else {
            showEmptyState();
        }
        renderPagination(1);
        return;
    }
    
    alertsBody.innerHTML = '';
    slice.forEach(alert => {
        const tr = document.createElement('tr');
        
        // Build action buttons based on role
        let actionButtons = `<button class="pill small view-alert" data-id="${alert.id}">Voir</button>`;
        
        // Only show assign button for admins
        if (isUserAdmin()) {
            actionButtons += `<button class="pill small assign-alert" data-id="${alert.id}">Assigner</button>`;
        }
        
        tr.innerHTML = `
            <td>${formatDate(alert.time)}</td>
            <td>${alert.type}</td>
            <td><span class="badge ${getSeverityColor(alert.severity)}">${alert.severity}</span></td>
            <td>${alert.source || '-'}</td>
            <td style="max-width: 200px; overflow: hidden; text-overflow: ellipsis;" title="${alert.description}">${alert.description}</td>
            <td><span class="badge ${getStatusColor(alert.status)}">${alert.status}</span></td>
            <td>${alert.assigned}</td>
            <td>${actionButtons}</td>
        `;
        alertsBody.appendChild(tr);
    });
    
    // Add event listeners
    alertsBody.querySelectorAll('.view-alert').forEach(btn => {
        btn.addEventListener('click', () => {
            const alertId = parseInt(btn.dataset.id);
            showAlertDetails(alertId);
        });
    });
    
    // Only add assign listeners for admins
    if (isUserAdmin()) {
        alertsBody.querySelectorAll('.assign-alert').forEach(btn => {
            btn.addEventListener('click', () => {
                const alertId = parseInt(btn.dataset.id);
                assignAlertToMe(alertId);
            });
        });
    }
    
    renderPagination(pages);
}

// Format date helper
function formatDate(dateString) {
    if (!dateString) return '-';
    const date = new Date(dateString);
    if (isNaN(date.getTime())) return '-';
    return date.toLocaleString('fr-FR', {
        day: '2-digit',
        month: '2-digit',
        hour: '2-digit',
        minute: '2-digit',
        second: '2-digit'
    });
}

// Get severity color helper
function getSeverityColor(severity) {
    if (!severity) return 'badge-info';
    switch (severity.toUpperCase()) {
        case 'HIGH':
        case 'CRITICAL':
            return 'badge-danger';
        case 'MEDIUM':
            return 'badge-warning';
        case 'LOW':
            return 'badge-success';
        default:
            return 'badge-info';
    }
}

// Get status color helper
function getStatusColor(status) {
    if (!status) return 'badge-secondary';
    switch (status.toLowerCase()) {
        case 'active':
        case 'open':
            return 'badge-danger';
        case 'investigating':
            return 'badge-warning';
        case 'resolved':
            return 'badge-success';
        case 'false positive':
            return 'badge-info';
        case 'désactivé':
            return 'badge-secondary';
        default:
            return 'badge-secondary';
    }
}

// Check if current user is admin
function isUserAdmin() {
    return typeof isAdmin !== 'undefined' && isAdmin === true;
}

// Show alert details
function showAlertDetails(alertId) {
    const alert = allAlerts.find(a => a.id === alertId);
    if (!alert) return;
    
    selectedAlert = alert;
    const panel = document.getElementById('alertDetailsPanel');
    const title = document.getElementById('alertDetailsTitle');
    const content = document.getElementById('alertDetailsContent');
    
    title.textContent = `${alert.type} - ${alert.source}`;
    
    // Check if alert is disabled (désactivé)
    const isAlertDisabled = alert.status && alert.status.toLowerCase() === 'désactivé';
    
    // Build action buttons based on user role and alert status
    let actionButtons = '';
    
    // For analysts: hide action buttons if alert is disabled
    // For admins: always show all buttons
    if (isUserAdmin()) {
        // Admin sees all buttons
        actionButtons = `
            <button class="pill" id="resolveAlert">✓ Marquer Résolu</button>
            <button class="pill" id="falsePositive">✗ Faux Positif</button>
            <button class="pill" id="escalateAlert">⬆ Escalader</button>
            <button class="pill" id="deleteAlert" style="background: #ef4444;">🗑 Supprimer</button>
        `;
    } else {
        // Analyst: show action buttons only if alert is NOT disabled
        if (!isAlertDisabled) {
            actionButtons = `
                <button class="pill" id="resolveAlert">✓ Marquer Résolu</button>
                <button class="pill" id="falsePositive">✗ Faux Positif</button>
                <button class="pill" id="escalateAlert">⬆ Escalader</button>
            `;
        }
    }
    
    // Build note message
    let noteMessage = '';
    if (!isUserAdmin()) {
        if (isAlertDisabled) {
            noteMessage = '<p style="margin-top: 8px; font-size: 12px; color: var(--muted);"><em>Cette alerte est désactivée. Aucune action n\'est disponible.</em></p>';
        } else {
            noteMessage = '<p style="margin-top: 8px; font-size: 12px; color: var(--muted);"><em>Note: En tant qu\'analyste, marquer comme Résolu ou Faux Positif désactivera l\'alerte.</em></p>';
        }
    }
    
    content.innerHTML = `
        <div style="display: grid; grid-template-columns: repeat(2, 1fr); gap: 16px;">
            <div>
                <h4>Informations</h4>
                <table style="font-size: 13px;">
                    <tr><td><strong>ID:</strong></td><td>${alert.id}</td></tr>
                    <tr><td><strong>Type:</strong></td><td>${alert.type}</td></tr>
                    <tr><td><strong>Sévérité:</strong></td><td><span class="badge ${getSeverityColor(alert.severity)}">${alert.severity}</span></td></tr>
                    <tr><td><strong>Statut:</strong></td><td><span class="badge ${getStatusColor(alert.status)}">${alert.status}</span></td></tr>
                </table>
            </div>
            <div>
                <h4>Contexte</h4>
                <table style="font-size: 13px;">
                    <tr><td><strong>Source:</strong></td><td>${alert.source}</td></tr>
                    <tr><td><strong>Assigné à:</strong></td><td>${alert.assigned}</td></tr>
                    <tr><td><strong>Détecté le:</strong></td><td>${formatDate(alert.time)}</td></tr>
                </table>
            </div>
        </div>
        
        <div style="margin-top: 16px;">
            <h4>Description Détailée</h4>
            <p>${alert.description}</p>
        </div>
        
        <div style="margin-top: 16px;">
            <h4>Actions</h4>
            ${actionButtons ? `<div style="display: flex; gap: 8px; flex-wrap: wrap;">${actionButtons}</div>` : '<p style="color: var(--muted);"><em>Aucune action disponible</em></p>'}
            ${noteMessage}
        </div>
    `;
    
    // Show panel
    panel.style.display = 'block';
    panel.scrollIntoView({ behavior: 'smooth' });
    
    // Add event listeners to action buttons (only if they exist)
    const resolveBtn = document.getElementById('resolveAlert');
    const falsePositiveBtn = document.getElementById('falsePositive');
    const escalateBtn = document.getElementById('escalateAlert');
    const deleteBtn = document.getElementById('deleteAlert');
    
    if (resolveBtn) {
        resolveBtn.addEventListener('click', () => updateAlertStatus(alertId, 'Resolved'));
    }
    if (falsePositiveBtn) {
        falsePositiveBtn.addEventListener('click', () => updateAlertStatus(alertId, 'False Positive'));
    }
    if (escalateBtn) {
        escalateBtn.addEventListener('click', () => escalateAlert(alertId));
    }
    if (deleteBtn) {
        deleteBtn.addEventListener('click', () => deleteAlert(alertId));
    }
}

// Update alert status via API
async function updateAlertStatus(alertId, status) {
    try {
        const response = await fetch(`${API_BASE}/${alertId}/status`, {
            method: 'PUT',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ status: status })
        });
        
        if (response.ok) {
            const updatedAlert = await response.json();
            // Reload from database to ensure consistency
            await loadAlerts();
            
            // Show appropriate message based on actual status
            if (updatedAlert.status === 'Désactivé') {
                showNotification(`Alerte #${alertId} désactivée`);
            } else {
                showNotification(`Alerte #${alertId} - Statut: ${updatedAlert.status}`);
            }
            document.getElementById('alertDetailsPanel').style.display = 'none';
        }
    } catch (error) {
        console.error('Error updating alert:', error);
        showNotification('Erreur lors de la mise à jour', 'error');
    }
}

// Assign alert to me via API
async function assignAlertToMe(alertId) {
    // Ouvrir le modal de sélection d'analyste
    showAssignAnalystModal(alertId);
}

// Afficher le modal de sélection d'analyste
async function showAssignAnalystModal(alertId) {
    try {
        // Charger la liste des analystes depuis l'API
        const response = await fetch(`${API_BASE}/analysts`);
        if (!response.ok) {
            showNotification('Erreur lors du chargement des analystes', 'error');
            return;
        }
        
        const analysts = await response.json();
        
        if (analysts.length === 0) {
            showNotification('Aucun analyste disponible', 'error');
            return;
        }
        
        // Créer le modal
        const modal = document.createElement('div');
        modal.className = 'modal assign-modal';
        modal.id = 'assignAnalystModal';
        modal.innerHTML = `
            <div class="modal-content" style="background: var(--card); padding: 24px; border-radius: 12px; max-width: 450px; margin: 100px auto; box-shadow: 0 10px 40px rgba(0,0,0,0.2);">
                <div class="table-header">
                    <div>
                        <div class="title">Assigner l'Alerte #${alertId}</div>
                        <div class="subtitle">Sélectionnez un analyste</div>
                    </div>
                    <button class="pill close-modal" style="padding: 8px 12px;">✕</button>
                </div>
                
                <div style="margin-top: 20px;">
                    <label style="display: block; margin-bottom: 8px; font-weight: 600; color: var(--text);">
                        Choisir un Analyste
                    </label>
                    <select id="analystSelect" style="width: 100%; padding: 12px; border-radius: 8px; border: 1px solid var(--border); background: var(--glass); color: var(--text); font-size: 14px;">
                        <option value="">-- Sélectionner un analyste --</option>
                        ${analysts.map(analyst => `
                            <option value="${analyst.username}">
                                ${analyst.username} (${analyst.roles})
                            </option>
                        `).join('')}
                    </select>
                </div>
                
                <div style="display: flex; gap: 12px; margin-top: 24px;">
                    <button class="pill" id="confirmAssign" style="flex: 1; background: var(--primary); color: white; padding: 12px;">
                        ✓ Assigner
                    </button>
                    <button class="pill close-modal" style="flex: 1; padding: 12px;">
                        Annuler
                    </button>
                </div>
            </div>
        `;
        
        modal.style.cssText = `
            position: fixed;
            top: 0;
            left: 0;
            width: 100%;
            height: 100%;
            background: rgba(0,0,0,0.5);
            z-index: 10000;
            display: flex;
            align-items: flex-start;
            justify-content: center;
            backdrop-filter: blur(4px);
        `;
        
        document.body.appendChild(modal);
        
        // Événement pour fermer le modal
        modal.querySelectorAll('.close-modal').forEach(btn => {
            btn.addEventListener('click', () => modal.remove());
        });
        
        // Fermer en cliquant en dehors
        modal.addEventListener('click', (e) => {
            if (e.target === modal) modal.remove();
        });
        
        // Événement pour confirmer l'assignation
        document.getElementById('confirmAssign').addEventListener('click', async () => {
            const selectedAnalyst = document.getElementById('analystSelect').value;
            
            if (!selectedAnalyst) {
                showNotification('Veuillez sélectionner un analyste', 'error');
                return;
            }
            
            await assignAlertToAnalyst(alertId, selectedAnalyst);
            modal.remove();
        });
        
    } catch (error) {
        console.error('Error loading analysts:', error);
        showNotification('Erreur de connexion au serveur', 'error');
    }
}

// Assigner une alerte à un analyste spécifique
async function assignAlertToAnalyst(alertId, analystUsername) {
    try {
        const response = await fetch(`${API_BASE}/${alertId}/assign`, {
            method: 'PUT',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ assignedTo: analystUsername })
        });
        
        if (response.ok) {
            await loadAlerts();
            showNotification(`Alerte #${alertId} assignée à ${analystUsername}`);
        } else {
            showNotification('Erreur lors de l\'assignation', 'error');
        }
    } catch (error) {
        console.error('Error assigning alert:', error);
        showNotification('Erreur lors de l\'assignation', 'error');
    }
}

// Escalate alert
async function escalateAlert(alertId) {
    try {
        await fetch(`${API_BASE}/${alertId}/assign`, {
            method: 'PUT',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ assignedTo: 'Manager' })
        });
        
        await loadAlerts();
        showNotification(`Alerte #${alertId} escaladée au Manager`);
        document.getElementById('alertDetailsPanel').style.display = 'none';
    } catch (error) {
        console.error('Error escalating alert:', error);
        showNotification('Erreur lors de l\'escalade', 'error');
    }
}

// Delete alert - Only admins can delete
async function deleteAlert(alertId) {
    // Double check - only admins can delete
    if (!isUserAdmin()) {
        showNotification('Seul un administrateur peut supprimer une alerte', 'error');
        return;
    }
    
    if (!confirm('Êtes-vous sûr de vouloir supprimer cette alerte ?')) return;
    
    try {
        const response = await fetch(`${API_BASE}/${alertId}`, {
            method: 'DELETE'
        });
        
        if (response.ok) {
            await loadAlerts();
            showNotification(`Alerte #${alertId} supprimée`);
            document.getElementById('alertDetailsPanel').style.display = 'none';
        } else if (response.status === 403) {
            const error = await response.json();
            showNotification(error.error || 'Accès refusé', 'error');
        } else {
            showNotification('Erreur lors de la suppression', 'error');
        }
    } catch (error) {
        console.error('Error deleting alert:', error);
        showNotification('Erreur lors de la suppression', 'error');
    }
}

// Generate alerts from logs (triggers DetectionEngine)
async function generateAlerts() {
    try {
        showNotification('Analyse des logs en cours...');
        const response = await fetch(`${API_BASE}/generate`, { method: 'POST' });
        if (response.ok) {
            const result = await response.json();
            showNotification(`${result.logsProcessed} logs analysés - Alertes générées`);
            await loadAlerts();
        } else {
            showNotification('Erreur lors de la génération', 'error');
        }
    } catch (error) {
        console.error('Error generating alerts:', error);
        showNotification('Erreur de connexion', 'error');
    }
}

// Show notification
function showNotification(message, type = 'success') {
    const notification = document.createElement('div');
    notification.className = 'toast';
    notification.textContent = message;
    notification.style.cssText = `
        position: fixed;
        bottom: 20px;
        right: 20px;
        background: ${type === 'error' ? '#ef4444' : 'var(--primary)'};
        color: white;
        padding: 12px 20px;
        border-radius: 8px;
        z-index: 10000;
        box-shadow: 0 4px 12px rgba(0,0,0,0.15);
    `;
    document.body.appendChild(notification);
    setTimeout(() => notification.remove(), 3000);
}

// Render pagination
function renderPagination(pages) {
    const prevBtn = document.getElementById('prevPage');
    const nextBtn = document.getElementById('nextPage');
    const pageInfo = document.getElementById('pageInfo');
    
    if (prevBtn && nextBtn && pageInfo) {
        prevBtn.disabled = currentPage === 1;
        nextBtn.disabled = currentPage === pages;
        pageInfo.textContent = `Page ${currentPage} / ${pages} (${currentAlerts.length} alertes)`;
        
        prevBtn.onclick = () => { if (currentPage > 1) { currentPage--; renderAlertsTable(); } };
        nextBtn.onclick = () => { if (currentPage < pages) { currentPage++; renderAlertsTable(); } };
    }
}

// Setup event listeners
function setupEventListeners() {
    // Filters
    document.getElementById('applyFilters')?.addEventListener('click', applyFilters);
    document.getElementById('resetFilters')?.addEventListener('click', () => {
        document.getElementById('severityFilter').value = '';
        document.getElementById('statusFilter').value = '';
        document.getElementById('typeFilter').value = '';
        currentAlerts = [...allAlerts];
        currentPage = 1;
        renderAlertsTable();
    });
    
    // Page size
    document.getElementById('pageSize')?.addEventListener('change', () => {
        currentPage = 1;
        renderAlertsTable();
    });
    
    // Export
    document.getElementById('exportAlerts')?.addEventListener('click', () => {
        exportToCSV(currentAlerts, 'siem-alerts');
    });
    
    // Generate alerts from logs
    document.getElementById('generateAlerts')?.addEventListener('click', generateAlerts);
    
    // Create alert manually
    document.getElementById('createAlert')?.addEventListener('click', showCreateAlertModal);
    
    // Refresh (reload from database)
    document.getElementById('refreshAlerts')?.addEventListener('click', loadAlerts);
    
    // Close details
    document.getElementById('closeDetails')?.addEventListener('click', () => {
        document.getElementById('alertDetailsPanel').style.display = 'none';
    });
    
    // Sorting
    document.querySelectorAll('th.sortable').forEach(th => {
        th.style.cursor = 'pointer';
        th.addEventListener('click', () => {
            const key = th.dataset.key;
            if (sortState.key === key) {
                sortState.dir = sortState.dir === 'asc' ? 'desc' : 'asc';
            } else {
                sortState.key = key;
                sortState.dir = 'asc';
            }
            renderAlertsTable();
        });
    });
    
    // Global search
    document.getElementById('globalSearch')?.addEventListener('keyup', (e) => {
        if (e.key === 'Enter') {
            const q = e.target.value.trim().toLowerCase();
            if (!q) {
                currentAlerts = [...allAlerts];
            } else {
                currentAlerts = allAlerts.filter(a =>
                    (a.source && a.source.toLowerCase().includes(q)) ||
                    (a.type && a.type.toLowerCase().includes(q)) ||
                    (a.description && a.description.toLowerCase().includes(q)) ||
                    (a.status && a.status.toLowerCase().includes(q))
                );
            }
            currentPage = 1;
            renderAlertsTable();
        }
    });
    
    // Theme toggle
    document.getElementById('themeToggle')?.addEventListener('click', () => {
        const body = document.body;
        const current = body.getAttribute('data-theme');
        const newTheme = current === 'dark' ? 'light' : 'dark';
        body.setAttribute('data-theme', newTheme);
        localStorage.setItem('siem-theme', newTheme);
    });
    
    // Sidebar toggle
    document.getElementById('toggleSidebar')?.addEventListener('click', () => {
        document.getElementById('sidebar')?.classList.toggle('collapsed');
    });
}

// Export to CSV
function exportToCSV(data, filename) {
    if (!data || data.length === 0) {
        showNotification('Aucune donnée à exporter', 'error');
        return;
    }
    
    const headers = ['ID', 'Time', 'Type', 'Severity', 'Source', 'Description', 'Status', 'Assigned'];
    const csvContent = [
        headers.join(','),
        ...data.map(a => [
            a.id, a.time, a.type, a.severity, a.source, 
            `"${(a.description || '').replace(/"/g, '""')}"`, 
            a.status, a.assigned
        ].join(','))
    ].join('\n');
    
    const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' });
    const link = document.createElement('a');
    link.href = URL.createObjectURL(blob);
    link.download = `${filename}_${new Date().toISOString().slice(0, 10)}.csv`;
    link.click();
    showNotification('Export CSV téléchargé');
}

// Show create alert modal
function showCreateAlertModal() {
    const modal = document.createElement('div');
    modal.className = 'modal';
    modal.innerHTML = `
        <div class="modal-content" style="background: var(--card); padding: 24px; border-radius: 12px; max-width: 500px; margin: 100px auto;">
            <div class="table-header">
                <div>
                    <div class="title">Créer une Nouvelle Alerte</div>
                    <div class="subtitle">Alerte manuelle (sera enregistrée en base)</div>
                </div>
                <button class="pill close-modal">✕</button>
            </div>
            
            <div style="margin-top: 16px; display: flex; flex-direction: column; gap: 12px;">
                <div>
                    <label style="display: block; margin-bottom: 4px; font-weight: 600;">Type d'Alerte</label>
                    <select id="newAlertType" style="width: 100%;">
                        <option value="BRUTE_FORCE">Brute Force</option>
                        <option value="PORT_SCAN">Port Scan</option>
                        <option value="MALWARE">Malware</option>
                        <option value="UNAUTHORIZED_ACCESS">Accès Non Autorisé</option>
                        <option value="SQL_INJECTION">SQL Injection</option>
                        <option value="DDOS">Attaque DDoS</option>
                        <option value="XSS_ATTACK">XSS Attack</option>
                        <option value="DATA_EXFILTRATION">Exfiltration de Données</option>
                    </select>
                </div>
                
                <div>
                    <label style="display: block; margin-bottom: 4px; font-weight: 600;">Sévérité</label>
                    <select id="newAlertSeverity" style="width: 100%;">
                        <option value="Low">Basse</option>
                        <option value="Medium" selected>Moyenne</option>
                        <option value="High">Haute</option>
                    </select>
                </div>
                
                <div>
                    <label style="display: block; margin-bottom: 4px; font-weight: 600;">IP Source *</label>
                    <input id="newAlertSource" type="text" placeholder="Ex: 192.168.1.100" style="width: 100%;">
                </div>
                
                <div>
                    <label style="display: block; margin-bottom: 4px; font-weight: 600;">Description *</label>
                    <textarea id="newAlertDescription" placeholder="Description détaillée de l'alerte..." rows="3" style="width: 100%; resize: vertical;"></textarea>
                </div>
                
                <div style="display: flex; gap: 8px; margin-top: 16px;">
                    <button class="pill" id="saveNewAlert" style="flex: 1; background: var(--primary); color: white;">Créer l'Alerte</button>
                    <button class="pill close-modal" style="flex: 1;">Annuler</button>
                </div>
            </div>
        </div>
    `;
    
    modal.style.cssText = `
        position: fixed;
        top: 0;
        left: 0;
        width: 100%;
        height: 100%;
        background: rgba(0,0,0,0.5);
        z-index: 10000;
        display: flex;
        align-items: flex-start;
    `;
    
    document.body.appendChild(modal);
    
    // Close modal
    modal.querySelectorAll('.close-modal').forEach(btn => {
        btn.addEventListener('click', () => modal.remove());
    });
    
    // Save new alert to database
    modal.querySelector('#saveNewAlert').addEventListener('click', async () => {
        const type = modal.querySelector('#newAlertType').value;
        const severity = modal.querySelector('#newAlertSeverity').value;
        const sourceIp = modal.querySelector('#newAlertSource').value.trim();
        const description = modal.querySelector('#newAlertDescription').value.trim();
        
        if (!sourceIp || !description) {
            alert('Veuillez remplir tous les champs obligatoires (*)');
            return;
        }
        
        try {
            const response = await fetch(API_BASE, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ type, severity, sourceIp, description })
            });
            
            if (response.ok) {
                modal.remove();
                await loadAlerts(); // Reload from database
                showNotification(`Nouvelle alerte créée: ${type}`);
            } else {
                showNotification('Erreur lors de la création', 'error');
            }
        } catch (error) {
            console.error('Error creating alert:', error);
            showNotification('Erreur de connexion', 'error');
        }
    });
}

// Initialize when DOM is loaded
document.addEventListener('DOMContentLoaded', initAlerts);

// Load saved theme
const savedTheme = localStorage.getItem('siem-theme');
if (savedTheme) {
    document.body.setAttribute('data-theme', savedTheme);
}