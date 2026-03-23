/* --------------------------
   SIEM PRO - Devices Page JS
   Gestion des appareils
   -------------------------- */

// Initialize devices page
document.addEventListener('DOMContentLoaded', function() {
    initTheme();
    initSidebar();
    initModals();
    initEditButtons();
    initGlobalSearch();
    
    console.log('Devices page initialized');
    console.log('Device cards found:', document.querySelectorAll('.device-card').length);
    console.log('Edit buttons found:', document.querySelectorAll('.edit-btn').length);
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
    const toggleSidebar = document.getElementById('toggleSidebar');
    const sidebar = document.getElementById('sidebar');
    
    // Load saved state
    const savedState = localStorage.getItem('siem-sidebar') || 'expanded';
    if (savedState === 'collapsed' && sidebar) {
        sidebar.classList.add('collapsed');
    }
    
    if (toggleSidebar && sidebar) {
        toggleSidebar.addEventListener('click', () => {
            sidebar.classList.toggle('collapsed');
            const state = sidebar.classList.contains('collapsed') ? 'collapsed' : 'expanded';
            localStorage.setItem('siem-sidebar', state);
        });
    }
}

/* --------------------------
   Modal Management
   -------------------------- */
function initModals() {
    // Add Modal
    const addModal = document.getElementById('addModal');
    const addDeviceBtn = document.getElementById('addDeviceBtn');
    const addFirstDeviceBtn = document.getElementById('addFirstDeviceBtn');
    const closeAddModalBtn = document.getElementById('closeAddModal');
    
    if (addDeviceBtn) {
        addDeviceBtn.addEventListener('click', () => openModal(addModal));
    }
    
    if (addFirstDeviceBtn) {
        addFirstDeviceBtn.addEventListener('click', () => openModal(addModal));
    }
    
    if (closeAddModalBtn) {
        closeAddModalBtn.addEventListener('click', () => closeModal(addModal));
    }
    
    // Edit Modal
    const editModal = document.getElementById('editModal');
    const closeEditModalBtn = document.getElementById('closeEditModal');
    
    if (closeEditModalBtn) {
        closeEditModalBtn.addEventListener('click', () => closeModal(editModal));
    }
    
    // Close modal on overlay click
    document.querySelectorAll('.modal-overlay').forEach(overlay => {
        overlay.addEventListener('click', (e) => {
            if (e.target === overlay) {
                closeModal(overlay);
            }
        });
    });
    
    // Close modal on Escape key
    document.addEventListener('keydown', (e) => {
        if (e.key === 'Escape') {
            document.querySelectorAll('.modal-overlay.active').forEach(modal => {
                closeModal(modal);
            });
        }
    });
}

function openModal(modal) {
    if (modal) {
        modal.classList.add('active');
    }
}

function closeModal(modal) {
    if (modal) {
        modal.classList.remove('active');
    }
}

/* --------------------------
   Edit Device Functionality
   -------------------------- */
function initEditButtons() {
    const editModal = document.getElementById('editModal');
    const editForm = document.getElementById('editForm');
    
    document.querySelectorAll('.edit-btn').forEach(btn => {
        btn.addEventListener('click', function(e) {
            e.preventDefault();
            
            const id = this.getAttribute('data-id');
            const name = this.getAttribute('data-name') || '';
            const ip = this.getAttribute('data-ip') || '';
            const status = this.getAttribute('data-status') || 'Offline';
            
            console.log('Edit clicked:', { id, name, ip, status });
            
            if (editForm) {
                editForm.action = '/devices/update/' + id;
            }
            
            const editName = document.getElementById('editName');
            const editIp = document.getElementById('editIp');
            const editStatus = document.getElementById('editStatus');
            
            if (editName) editName.value = name;
            if (editIp) editIp.value = ip;
            if (editStatus) editStatus.value = status;
            
            openModal(editModal);
        });
    });
}

/* --------------------------
   Global Search
   -------------------------- */
function initGlobalSearch() {
    const globalSearch = document.getElementById('globalSearch');
    
    if (globalSearch) {
        globalSearch.addEventListener('input', (e) => {
            const search = e.target.value.toLowerCase();
            
            // Filter device cards
            document.querySelectorAll('.device-card').forEach(card => {
                const name = card.querySelector('.device-name')?.textContent.toLowerCase() || '';
                const ip = card.querySelector('.device-ip')?.textContent.toLowerCase() || '';
                card.style.display = (name.includes(search) || ip.includes(search)) ? '' : 'none';
            });
            
            // Filter table rows
            document.querySelectorAll('tbody tr').forEach(row => {
                const text = row.textContent.toLowerCase();
                row.style.display = text.includes(search) ? '' : 'none';
            });
        });
    }
}

/* --------------------------
   Utility Functions
   -------------------------- */
function confirmDelete(message) {
    return confirm(message || 'Êtes-vous sûr de vouloir supprimer cet appareil?');
}

// Export functions for global access
window.openModal = openModal;
window.closeModal = closeModal;
window.confirmDelete = confirmDelete;
