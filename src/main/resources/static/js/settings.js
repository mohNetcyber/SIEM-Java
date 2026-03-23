/* --------------------------
   SIEM PRO - Settings Page JS
   Gestion des paramètres
   -------------------------- */

// Initialize settings page
document.addEventListener('DOMContentLoaded', function() {
    initTheme();
    initSidebar();
    initEditModal();
    
    console.log('Settings page initialized');
});

/* --------------------------
   Theme Management
   -------------------------- */
function initTheme() {
    const themeToggle = document.getElementById('themeToggle');
    const body = document.body;
    
    // Load saved theme
    const savedTheme = localStorage.getItem('siem-theme') || 'light';
    body.setAttribute('data-theme', savedTheme);
    updateThemeIcon(savedTheme);
    
    if (themeToggle) {
        themeToggle.addEventListener('click', () => {
            const currentTheme = body.getAttribute('data-theme');
            const newTheme = currentTheme === 'light' ? 'dark' : 'light';
            body.setAttribute('data-theme', newTheme);
            localStorage.setItem('siem-theme', newTheme);
            updateThemeIcon(newTheme);
        });
    }
}

function updateThemeIcon(theme) {
    const themeToggle = document.getElementById('themeToggle');
    if (!themeToggle) return;
    
    const icon = themeToggle.querySelector('.theme-icon');
    const label = themeToggle.querySelector('.theme-label');
    
    if (icon && label) {
        if (theme === 'dark') {
            icon.textContent = '☀️';
            label.textContent = 'Light Mode';
        } else {
            icon.textContent = '🌙';
            label.textContent = 'Dark Mode';
        }
    }
}

/* --------------------------
   Sidebar Management
   -------------------------- */
function initSidebar() {
    const toggleBtn = document.getElementById('toggleSidebar');
    const sidebar = document.getElementById('sidebar');
    
    // Load saved state
    const savedState = localStorage.getItem('siem-sidebar') || 'expanded';
    if (savedState === 'collapsed' && sidebar) {
        sidebar.classList.add('collapsed');
    }
    
    if (toggleBtn && sidebar) {
        toggleBtn.addEventListener('click', () => {
            sidebar.classList.toggle('collapsed');
            const state = sidebar.classList.contains('collapsed') ? 'collapsed' : 'expanded';
            localStorage.setItem('siem-sidebar', state);
        });
    }
}

/* --------------------------
   Edit User Modal
   -------------------------- */
function initEditModal() {
    const modal = document.getElementById('editModal');
    
    if (modal) {
        // Close on outside click
        modal.addEventListener('click', (e) => {
            if (e.target === modal) {
                closeEditModal();
            }
        });
        
        // Close on Escape key
        document.addEventListener('keydown', (e) => {
            if (e.key === 'Escape' && modal.style.display === 'flex') {
                closeEditModal();
            }
        });
    }
}

function openEditModal(id, username, roles) {
    const modal = document.getElementById('editModal');
    const form = document.getElementById('editUserForm');
    
    if (!modal || !form) return;
    
    form.action = '/settings/users/update/' + id;
    
    const editUsername = document.getElementById('editUsername');
    const editPassword = document.getElementById('editPassword');
    const editRole = document.getElementById('editRole');
    
    if (editUsername) editUsername.value = username;
    if (editPassword) editPassword.value = '';
    if (editRole) editRole.value = roles;
    
    modal.style.display = 'flex';
}

function closeEditModal() {
    const modal = document.getElementById('editModal');
    if (modal) {
        modal.style.display = 'none';
    }
}

/* --------------------------
   Form Validation
   -------------------------- */
function validatePasswordMatch() {
    const newPassword = document.getElementById('newPassword');
    const confirmPassword = document.getElementById('confirmPassword');
    
    if (newPassword && confirmPassword) {
        if (newPassword.value !== confirmPassword.value) {
            confirmPassword.setCustomValidity('Les mots de passe ne correspondent pas');
            return false;
        } else {
            confirmPassword.setCustomValidity('');
            return true;
        }
    }
    return true;
}

function confirmDelete(message) {
    return confirm(message || 'Êtes-vous sûr de vouloir supprimer cet utilisateur?');
}

// Export functions for global access
window.openEditModal = openEditModal;
window.closeEditModal = closeEditModal;
window.validatePasswordMatch = validatePasswordMatch;
window.confirmDelete = confirmDelete;
