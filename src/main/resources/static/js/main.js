/* --------------------------
   Main JS - Shared functionality
   -------------------------- */

// Theme management
function initTheme() {
    const savedTheme = localStorage.getItem('siem-theme') || 'light';
    document.body.setAttribute('data-theme', savedTheme);
    updateThemeToggle(savedTheme);
}

function toggleTheme() {
    const currentTheme = document.body.getAttribute('data-theme');
    const newTheme = currentTheme === 'light' ? 'dark' : 'light';
    document.body.setAttribute('data-theme', newTheme);
    localStorage.setItem('siem-theme', newTheme);
    updateThemeToggle(newTheme);
}

function updateThemeToggle(theme) {
    const themeIcon = document.querySelector('.theme-icon');
    const themeLabel = document.querySelector('.theme-label');
    if (themeIcon && themeLabel) {
        themeIcon.textContent = theme === 'dark' ? '☀️' : '🌙';
        themeLabel.textContent = theme === 'dark' ? 'Light Mode' : 'Dark Mode';
    }
}

// Sidebar management
function initSidebar() {
    const savedState = localStorage.getItem('siem-sidebar') || 'expanded';
    if (savedState === 'collapsed') {
        document.getElementById('sidebar')?.classList.add('collapsed');
    }
}

function toggleSidebar() {
    const sidebar = document.getElementById('sidebar');
    if (sidebar) {
        sidebar.classList.toggle('collapsed');
        const state = sidebar.classList.contains('collapsed') ? 'collapsed' : 'expanded';
        localStorage.setItem('siem-sidebar', state);
    }
}

// Notifications
function initNotifications() {
    renderNotifications();
    updateNotificationCount();
}

function renderNotifications() {
    const list = document.getElementById('notificationsList');
    if (!list) return;
    
    list.innerHTML = sampleNotifications.map(notif => `
        <div class="notification-item ${notif.read ? 'read' : 'unread'}" data-id="${notif.id}">
            <div class="notification-icon ${notif.type}">
                ${notif.type === 'alert' ? '🚨' : notif.type === 'info' ? 'ℹ️' : '✅'}
            </div>
            <div class="notification-content">
                <div class="notification-title">${notif.title}</div>
                <div class="notification-message">${notif.message}</div>
                <div class="notification-time">${notif.time}</div>
            </div>
        </div>
    `).join('');
}

function updateNotificationCount() {
    const count = sampleNotifications.filter(n => !n.read).length;
    const countEl = document.getElementById('notifCount');
    if (countEl) {
        countEl.textContent = count;
        countEl.style.display = count > 0 ? 'inline' : 'none';
    }
}

function markAllNotificationsRead() {
    sampleNotifications.forEach(n => n.read = true);
    renderNotifications();
    updateNotificationCount();
}

// Notification dropdown toggle
function toggleNotifications() {
    const dropdown = document.getElementById('notificationsDropdown');
    if (dropdown) {
        dropdown.classList.toggle('show');
    }
}

// Format date for display
function formatDate(dateString) {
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

// Format date short
function formatDateShort(dateString) {
    const date = new Date(dateString);
    return date.toLocaleString('fr-FR', {
        month: '2-digit',
        day: '2-digit',
        hour: '2-digit',
        minute: '2-digit'
    });
}

// Get severity class
function getSeverityClass(severity) {
    switch (severity?.toLowerCase()) {
        case 'high':
        case 'critical':
            return 'severity-high';
        case 'medium':
            return 'severity-medium';
        case 'low':
            return 'severity-low';
        default:
            return '';
    }
}

// Get severity color (badge class)
function getSeverityColor(severity) {
    switch (severity?.toLowerCase()) {
        case 'high':
        case 'critical':
            return 'badge-danger';
        case 'medium':
            return 'badge-warning';
        case 'low':
            return 'badge-success';
        default:
            return 'badge-info';
    }
}

// Get status color (badge class)
function getStatusColor(status) {
    switch (status?.toLowerCase()) {
        case 'active':
        case 'open':
            return 'badge-danger';
        case 'investigating':
            return 'badge-warning';
        case 'resolved':
            return 'badge-success';
        case 'false positive':
            return 'badge-info';
        default:
            return 'badge-secondary';
    }
}

// Get action class
function getActionClass(action) {
    switch (action?.toUpperCase()) {
        case 'DENY':
        case 'DROP':
            return 'action-deny';
        case 'ALLOW':
            return 'action-allow';
        default:
            return '';
    }
}

// Export data to CSV
function exportToCSV(data, filename) {
    if (!data || data.length === 0) {
        alert('Aucune donnée à exporter');
        return;
    }
    
    const headers = Object.keys(data[0]);
    const csvContent = [
        headers.join(','),
        ...data.map(row => headers.map(h => `"${row[h] || ''}"`).join(','))
    ].join('\n');
    
    const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' });
    const link = document.createElement('a');
    link.href = URL.createObjectURL(blob);
    link.download = `${filename}_${new Date().toISOString().slice(0, 10)}.csv`;
    link.click();
}

// Export data to JSON
function exportToJSON(data, filename) {
    if (!data || data.length === 0) {
        alert('Aucune donnée à exporter');
        return;
    }
    
    const blob = new Blob([JSON.stringify(data, null, 2)], { type: 'application/json' });
    const link = document.createElement('a');
    link.href = URL.createObjectURL(blob);
    link.download = `${filename}_${new Date().toISOString().slice(0, 10)}.json`;
    link.click();
}

// Show toast notification
function showToast(message, type = 'info') {
    const toast = document.createElement('div');
    toast.className = `toast toast-${type}`;
    toast.textContent = message;
    document.body.appendChild(toast);
    
    setTimeout(() => toast.classList.add('show'), 10);
    setTimeout(() => {
        toast.classList.remove('show');
        setTimeout(() => toast.remove(), 300);
    }, 3000);
}

// Initialize common functionality
document.addEventListener('DOMContentLoaded', function() {
    // Initialize theme
    initTheme();
    
    // Initialize sidebar
    initSidebar();
    
    // Initialize notifications
    initNotifications();
    
    // Theme toggle
    const themeToggle = document.getElementById('themeToggle');
    if (themeToggle) {
        themeToggle.addEventListener('click', toggleTheme);
    }
    
    // Sidebar toggle
    const sidebarToggle = document.getElementById('toggleSidebar');
    if (sidebarToggle) {
        sidebarToggle.addEventListener('click', toggleSidebar);
    }
    
    // Notification button
    const notifBtn = document.getElementById('notifBtn');
    if (notifBtn) {
        notifBtn.addEventListener('click', function(e) {
            e.stopPropagation();
            toggleNotifications();
        });
    }
    
    // Mark all read button
    const markAllRead = document.getElementById('markAllRead');
    if (markAllRead) {
        markAllRead.addEventListener('click', markAllNotificationsRead);
    }
    
    // Close notification dropdown when clicking outside
    document.addEventListener('click', function(e) {
        const dropdown = document.getElementById('notificationsDropdown');
        const notifBtn = document.getElementById('notifBtn');
        if (dropdown && notifBtn && !notifBtn.contains(e.target)) {
            dropdown.classList.remove('show');
        }
    });
    
    // Global search
    const globalSearch = document.getElementById('globalSearch');
    if (globalSearch) {
        globalSearch.addEventListener('keyup', function(e) {
            if (e.key === 'Enter') {
                // Trigger search based on current page
                if (typeof applyAllFilters === 'function') {
                    document.getElementById('filterSrcIp').value = this.value;
                    applyAllFilters();
                }
            }
        });
    }
    
    // Initialize page-specific functionality
    if (typeof initLogs === 'function') {
        initLogs();
    }
    if (typeof initDashboard === 'function') {
        initDashboard();
    }
    if (typeof initAlerts === 'function') {
        initAlerts();
    }
});