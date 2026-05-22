// ─── Toast Notification ────────────────────────────────────────────
function showToast(msg, type = 'info', duration = 2500) {
    const existing = document.querySelector('.toast');
    if (existing) existing.remove();

    const icons = { success: '✓', error: '✗', warning: '!', info: 'i' };
    const toast = document.createElement('div');
    toast.className = `toast toast--${type}`;
    toast.innerHTML = `<span class="toast-icon">${icons[type] || icons.info}</span><span class="toast-msg">${msg}</span>`;
    document.body.appendChild(toast);

    requestAnimationFrame(() => {
        requestAnimationFrame(() => toast.classList.add('show'));
    });

    setTimeout(() => toast.classList.remove('show'), duration - 500);
    setTimeout(() => toast.remove(), duration);
}

// ─── Confirm Dialog ────────────────────────────────────────────────
function showConfirm(msg) {
    return new Promise(resolve => {
        const overlay = document.createElement('div');
        overlay.className = 'confirm-overlay';
        overlay.innerHTML = `
            <div class="confirm-dialog">
                <p class="confirm-msg">${msg}</p>
                <div class="confirm-btns">
                    <button class="btn-confirm-ok">确定</button>
                    <button class="btn-confirm-cancel">取消</button>
                </div>
            </div>`;
        document.body.appendChild(overlay);
        requestAnimationFrame(() => overlay.classList.add('show'));

        overlay.querySelector('.btn-confirm-ok').onclick = () => {
            overlay.classList.remove('show');
            setTimeout(() => overlay.remove(), 300);
            resolve(true);
        };
        overlay.querySelector('.btn-confirm-cancel').onclick = () => {
            overlay.classList.remove('show');
            setTimeout(() => overlay.remove(), 300);
            resolve(false);
        };
    });
}

// ─── Pill Selector ─────────────────────────────────────────────────
function createPillSelector(selectEl, callback) {
    const container = document.createElement('div');
    container.className = 'pill-selector';
    selectEl.style.display = 'none';
    selectEl.parentNode.insertBefore(container, selectEl.nextSibling);

    function render() {
        container.innerHTML = '';
        Array.from(selectEl.options).forEach(opt => {
            const pill = document.createElement('button');
            pill.type = 'button';
            pill.className = 'pill-option' + (opt.selected ? ' active' : '');
            pill.textContent = opt.textContent;
            pill.dataset.value = opt.value;
            pill.onclick = () => {
                selectEl.value = opt.value;
                container.querySelectorAll('.pill-option').forEach(p => p.classList.remove('active'));
                pill.classList.add('active');
                if (callback) callback(opt.value);
            };
            container.appendChild(pill);
        });
    }
    render();
    return { render, container };
}

// ─── Quantity Controls ─────────────────────────────────────────────
function changeQty(btn, delta) {
    const control = btn.closest('.qty-control');
    const display = control.querySelector('.qty-display');
    let val = parseInt(display.textContent) + delta;
    if (val < 1) val = 1;
    if (val > 99) val = 99;
    display.textContent = val;
    const card = btn.closest('.menu-card');
    if (card && window.updateCardQty) {
        window.updateCardQty(card.dataset.id, val);
    }
}
