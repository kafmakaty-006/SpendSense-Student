// SpendSense Student - Client-side Utilities
document.addEventListener('DOMContentLoaded', function () {
    const themeButton = document.querySelector('[data-theme-toggle]');
    let savedTheme = null;
    try { savedTheme = localStorage.getItem('spendsense-theme'); } catch (error) { /* Theme still works for this page. */ }
    const prefersDark = window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches;
    const applyTheme = function (theme) {
        document.documentElement.dataset.theme = theme;
        if (themeButton) {
            const dark = theme === 'dark';
            themeButton.textContent = dark ? 'Light theme' : 'Dark theme';
            themeButton.setAttribute('aria-label', dark ? 'Switch to light theme' : 'Switch to dark theme');
            themeButton.setAttribute('aria-pressed', String(dark));
        }
    };
    applyTheme(savedTheme || (prefersDark ? 'dark' : 'light'));
    if (themeButton) {
        themeButton.addEventListener('click', function () {
            const nextTheme = document.documentElement.dataset.theme === 'dark' ? 'light' : 'dark';
            try { localStorage.setItem('spendsense-theme', nextTheme); } catch (error) { /* Keep the selected theme for this page. */ }
            applyTheme(nextTheme);
        });
    }

    // Auto dismiss alerts after 5 seconds
    const alerts = document.querySelectorAll('.alert');
    alerts.forEach(function (alert) {
        setTimeout(function () {
            alert.style.transition = 'opacity 0.5s ease';
            alert.style.opacity = '0';
            setTimeout(() => alert.remove(), 500);
        }, 5000);
    });

    // Modal toggle helper
    window.toggleModal = function (modalId) {
        const modal = document.getElementById(modalId);
        if (modal) {
            modal.style.display = modal.style.display === 'flex' ? 'none' : 'flex';
        }
    };
});

