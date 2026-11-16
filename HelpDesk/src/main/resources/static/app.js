/**
 * Roosevelt University IT Help Desk System
 * Frontend Client Architecture (Connecting UI to Spring Boot REST APIs)
 */

document.addEventListener('DOMContentLoaded', () => {
    // Current application state
    let currentUser = null;
    let currentClosingTicketId = null;

    // DOM Elements
    const userSwitcher = document.getElementById('user-switcher-select');
    const userAvatar = document.getElementById('user-avatar');
    const userName = document.getElementById('user-name');
    const userRolePill = document.getElementById('user-role-pill');
    const logoutBtn = document.getElementById('logout-btn');

    const requesterView = document.getElementById('requester-view');
    const staffView = document.getElementById('staff-view');

    // Requester elements
    const ticketSubmitForm = document.getElementById('ticket-submit-form');
    const ticketCategory = document.getElementById('ticket-category');
    const ticketDescription = document.getElementById('ticket-description');
    const requesterTicketsTableBody = document.getElementById('requester-tickets-table-body');
    const requesterTicketCount = document.getElementById('requester-ticket-count');
    const refreshRequesterTicketsBtn = document.getElementById('refresh-requester-tickets-btn');

    // Staff elements
    const staffQueueSize = document.getElementById('staff-queue-size');
    const processNextTicketBtn = document.getElementById('process-next-ticket-btn');
    const staffTicketsTableBody = document.getElementById('staff-tickets-table-body');
    const closedTicketsTableBody = document.getElementById('closed-tickets-table-body');
    const closedTicketCount = document.getElementById('closed-ticket-count');
    const staffSearchInput = document.getElementById('staff-search-input');
    const staffCategoryFilter = document.getElementById('staff-category-filter');
    const sortPriorityBtn = document.getElementById('sort-priority-btn');
    const resetFiltersBtn = document.getElementById('reset-filters-btn');

    // Modal elements
    const closeModal = document.getElementById('close-modal');
    const closeTicketIdSpan = document.getElementById('close-ticket-id');
    const closeResolutionNote = document.getElementById('close-resolution-note');
    const modalConfirmCloseBtn = document.getElementById('modal-confirm-close-btn');
    const cancelCloseBtn = document.getElementById('cancel-close-btn');
    const modalCancelBtn = document.getElementById('modal-cancel-btn');
    const modalErrorMessage = document.getElementById('modal-error-message');

    // ================= INITIALIZATION & AUTH =================

    async function initApp() {
        setupEventListeners();
        // Initial login with user ID 3 (Jordan Lee, Staff) for full capability overview
        const defaultUserId = parseInt(userSwitcher.value, 10) || 3;
        await switchUser(defaultUserId);
    }

    async function switchUser(userId) {
        try {
            const response = await fetch('/api/auth/login', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ userId: userId })
            });

            if (!response.ok) {
                const err = await response.json();
                throw new Error(err.error || 'Failed to authenticate');
            }

            currentUser = await response.json();
            updateUserNav();
            updateViewForRole();
            showToast(`Signed in as ${currentUser.name} (${currentUser.role})`, 'info');
        } catch (error) {
            console.error('Auth error:', error);
            showToast(error.message, 'error');
        }
    }

    function updateUserNav() {
        if (!currentUser) return;

        // Generate initials
        const initials = currentUser.name
            .split(' ')
            .map(n => n[0])
            .join('')
            .substring(0, 2)
            .toUpperCase();

        userAvatar.textContent = initials;
        userName.textContent = currentUser.name;

        if (currentUser.isStaff) {
            userRolePill.textContent = 'IT STAFF';
            userRolePill.className = 'role-pill staff';
        } else {
            userRolePill.textContent = 'REQUESTER';
            userRolePill.className = 'role-pill requester';
        }

        userSwitcher.value = currentUser.userID;
    }

    function updateViewForRole() {
        if (!currentUser) return;

        if (currentUser.isStaff) {
            requesterView.style.display = 'none';
            staffView.style.display = 'block';
            loadStaffDashboard();
        } else {
            staffView.style.display = 'none';
            requesterView.style.display = 'block';
            loadRequesterTickets();
        }
    }

    // ================= REQUESTER LOGIC =================

    async function handleTicketSubmit(e) {
        e.preventDefault();

        const category = ticketCategory.value;
        const description = ticketDescription.value.trim();
        const selectedPriority = document.querySelector('input[name="priority"]:checked');

        if (!category) {
            showToast('Please select a category.', 'error');
            return;
        }
        if (!description) {
            showToast('Please provide a problem description.', 'error');
            return;
        }
        if (!selectedPriority) {
            showToast('Please select a priority level.', 'error');
            return;
        }

        const priority = selectedPriority.value;

        try {
            const response = await fetch('/api/tickets', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    category: category,
                    description: description,
                    priority: priority,
                    userId: currentUser.userID
                })
            });

            if (!response.ok) {
                const err = await response.json();
                throw new Error(err.error || 'Failed to submit ticket');
            }

            const newTicket = await response.json();
            showToast(`Ticket #${newTicket.ticketID} submitted successfully! (Priority: ${newTicket.priority})`, 'success');

            // Reset form
            ticketSubmitForm.reset();
            document.querySelector('input[name="priority"][value="MEDIUM"]').checked = true;

            // Reload user tickets
            loadRequesterTickets();
        } catch (error) {
            showToast(error.message, 'error');
        }
    }

    async function loadRequesterTickets() {
        if (!currentUser) return;

        try {
            const response = await fetch(`/api/tickets/my?userId=${currentUser.userID}`);
            if (!response.ok) {
                throw new Error('Failed to load tickets');
            }

            const tickets = await response.json();
            requesterTicketCount.textContent = tickets.length;

            if (tickets.length === 0) {
                requesterTicketsTableBody.innerHTML = `
                    <tr>
                        <td colspan="6" class="text-center empty-state">You have not submitted any tickets yet.</td>
                    </tr>
                `;
                return;
            }

            requesterTicketsTableBody.innerHTML = tickets.map(t => `
                <tr>
                    <td><strong>#${t.ticketID}</strong></td>
                    <td>${renderPriorityBadge(t.priority)}</td>
                    <td>${escapeHtml(t.category)}</td>
                    <td style="max-width: 320px;">${escapeHtml(t.description)}</td>
                    <td>${renderStatusBadge(t.status)}</td>
                    <td>
                        ${t.assignedTo ? `Assigned to: <strong>${escapeHtml(t.assignedTo.name)}</strong><br>` : ''}
                        ${t.resolutionNote ? `<span style="color: var(--status-closed); font-size: 0.8rem;">Resolution: ${escapeHtml(t.resolutionNote)}</span>` : '<span style="color: var(--text-muted); font-size: 0.8rem;">Pending resolution</span>'}
                    </td>
                </tr>
            `).join('');
        } catch (error) {
            console.error('Error loading requester tickets:', error);
            requesterTicketsTableBody.innerHTML = `
                <tr>
                    <td colspan="6" class="text-center text-danger">Error loading tickets.</td>
                </tr>
            `;
        }
    }

    // ================= IT STAFF LOGIC =================

    async function loadStaffDashboard() {
        await Promise.all([
            loadQueueSize(),
            loadStaffTickets(),
            loadClosedTickets()
        ]);
    }

    async function loadQueueSize() {
        try {
            const res = await fetch('/api/tickets/queue/size');
            if (res.ok) {
                const data = await res.json();
                staffQueueSize.textContent = data.size;
            }
        } catch (err) {
            console.error('Error loading queue size:', err);
        }
    }

    async function loadStaffTickets(queryString = '') {
        try {
            const url = '/api/tickets' + (queryString ? `?${queryString}` : '');
            const res = await fetch(url);
            if (!res.ok) {
                const err = await res.json();
                throw new Error(err.error || 'Failed to load tickets');
            }

            const tickets = await res.json();
            renderStaffTicketsTable(tickets);
        } catch (error) {
            console.error('Staff tickets error:', error);
            staffTicketsTableBody.innerHTML = `
                <tr>
                    <td colspan="8" class="text-center text-danger">${error.message}</td>
                </tr>
            `;
        }
    }

    function renderStaffTicketsTable(tickets) {
        if (!tickets || tickets.length === 0) {
            staffTicketsTableBody.innerHTML = `
                <tr>
                    <td colspan="8" class="text-center empty-state">No matching tickets found.</td>
                </tr>
            `;
            return;
        }

        staffTicketsTableBody.innerHTML = tickets.map(t => {
            const isClosed = t.status === 'CLOSED';
            return `
                <tr>
                    <td><strong>#${t.ticketID}</strong></td>
                    <td>${renderPriorityBadge(t.priority)}</td>
                    <td>${escapeHtml(t.category)}</td>
                    <td style="max-width: 280px;">${escapeHtml(t.description)}</td>
                    <td>${t.submittedBy ? escapeHtml(t.submittedBy.name) : 'Unknown'}</td>
                    <td>${renderStatusBadge(t.status)}</td>
                    <td>${t.assignedTo ? escapeHtml(t.assignedTo.name) : '<span style="color: var(--text-muted); font-style: italic;">Unassigned</span>'}</td>
                    <td>
                        <div class="table-actions">
                            ${!isClosed ? `
                                <select class="status-select-inline" onchange="window.handleStatusChange(${t.ticketID}, this.value)">
                                    <option value="OPEN" ${t.status === 'OPEN' ? 'selected' : ''}>Open</option>
                                    <option value="IN_PROGRESS" ${t.status === 'IN_PROGRESS' ? 'selected' : ''}>In Progress</option>
                                </select>
                                <button class="btn btn-danger btn-sm" onclick="window.openCloseModal(${t.ticketID}, '${t.status}')">
                                    Close
                                </button>
                            ` : `
                                <span style="font-size: 0.75rem; color: var(--status-closed); font-weight: 600;">Closed</span>
                            `}
                        </div>
                    </td>
                </tr>
            `;
        }).join('');
    }

    async function loadClosedTickets() {
        try {
            const res = await fetch('/api/tickets/closed');
            if (!res.ok) return;

            const tickets = await res.json();
            closedTicketCount.textContent = tickets.length;

            if (tickets.length === 0) {
                closedTicketsTableBody.innerHTML = `
                    <tr>
                        <td colspan="7" class="text-center empty-state">No closed tickets yet.</td>
                    </tr>
                `;
                return;
            }

            closedTicketsTableBody.innerHTML = tickets.map(t => `
                <tr>
                    <td><strong>#${t.ticketID}</strong></td>
                    <td>${renderPriorityBadge(t.priority)}</td>
                    <td>${escapeHtml(t.category)}</td>
                    <td style="max-width: 250px;">${escapeHtml(t.description)}</td>
                    <td>${t.submittedBy ? escapeHtml(t.submittedBy.name) : 'Unknown'}</td>
                    <td>${t.assignedTo ? escapeHtml(t.assignedTo.name) : 'Staff'}</td>
                    <td style="color: var(--status-closed); max-width: 300px;">
                        <strong>${escapeHtml(t.resolutionNote || 'No note recorded')}</strong>
                    </td>
                </tr>
            `).join('');
        } catch (err) {
            console.error('Error loading closed tickets:', err);
        }
    }

    async function handleProcessNextTicket() {
        try {
            const res = await fetch('/api/tickets/process-next', {
                method: 'POST'
            });

            const data = await res.json();
            if (!res.ok) {
                throw new Error(data.error || 'Failed to process next ticket');
            }

            if (data.message) {
                showToast(data.message, 'info');
            } else {
                showToast(`Now working on Ticket #${data.ticketID} [${data.priority}] — "${data.category}"`, 'success');
                loadStaffDashboard();
            }
        } catch (error) {
            showToast(error.message, 'error');
        }
    }

    // Window-exposed handlers for inline action buttons
    window.handleStatusChange = async function(ticketId, newStatus) {
        try {
            const res = await fetch(`/api/tickets/${ticketId}/status`, {
                method: 'PUT',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ status: newStatus })
            });

            if (!res.ok) {
                const err = await res.json();
                throw new Error(err.error || 'Failed to update status');
            }

            const updated = await res.json();
            showToast(`Ticket #${ticketId} status updated to ${updated.status}`, 'success');
            loadStaffDashboard();
        } catch (error) {
            showToast(error.message, 'error');
            loadStaffDashboard(); // Reset select
        }
    };

    window.openCloseModal = function(ticketId, currentStatus) {
        if (currentStatus !== 'IN_PROGRESS') {
            showToast(`Ticket #${ticketId} must be moved to IN_PROGRESS before closing.`, 'error');
            return;
        }

        currentClosingTicketId = ticketId;
        closeTicketIdSpan.textContent = ticketId;
        closeResolutionNote.value = '';
        modalErrorMessage.style.display = 'none';
        closeModal.style.display = 'flex';
        closeResolutionNote.focus();
    };

    function hideCloseModal() {
        closeModal.style.display = 'none';
        currentClosingTicketId = null;
        modalErrorMessage.style.display = 'none';
    }

    async function handleConfirmClose() {
        const note = closeResolutionNote.value.trim();
        if (!note) {
            modalErrorMessage.textContent = 'A resolution note is required to close a ticket.';
            modalErrorMessage.style.display = 'block';
            return;
        }

        try {
            const res = await fetch(`/api/tickets/${currentClosingTicketId}/close`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ resolutionNote: note })
            });

            if (!res.ok) {
                const err = await res.json();
                throw new Error(err.error || 'Failed to close ticket');
            }

            showToast(`Ticket #${currentClosingTicketId} closed successfully with resolution note!`, 'success');
            hideCloseModal();
            loadStaffDashboard();
        } catch (error) {
            modalErrorMessage.textContent = error.message;
            modalErrorMessage.style.display = 'block';
        }
    }

    // ================= EVENT LISTENERS =================

    function setupEventListeners() {
        // User switcher
        userSwitcher.addEventListener('change', (e) => {
            switchUser(parseInt(e.target.value, 10));
        });

        // Logout
        logoutBtn.addEventListener('click', async () => {
            await fetch('/api/auth/logout', { method: 'POST' });
            showToast('Logged out. Switching to default user.', 'info');
            switchUser(1); // switch to Sam
        });

        // Requester form
        ticketSubmitForm.addEventListener('submit', handleTicketSubmit);
        refreshRequesterTicketsBtn.addEventListener('click', loadRequesterTickets);

        // Staff actions
        processNextTicketBtn.addEventListener('click', handleProcessNextTicket);

        // Staff tabs
        document.querySelectorAll('.tab-btn').forEach(btn => {
            btn.addEventListener('click', (e) => {
                document.querySelectorAll('.tab-btn').forEach(b => b.classList.remove('active'));
                document.querySelectorAll('.tab-content').forEach(c => c.style.display = 'none');

                const targetTab = e.target.getAttribute('data-tab');
                e.target.classList.add('active');
                document.getElementById(targetTab).style.display = 'block';
            });
        });

        // Staff filters & search
        staffSearchInput.addEventListener('keydown', (e) => {
            if (e.key === 'Enter') {
                const id = staffSearchInput.value.trim();
                if (id) {
                    searchTicketById(id);
                } else {
                    loadStaffTickets();
                }
            }
        });

        staffCategoryFilter.addEventListener('change', (e) => {
            const cat = e.target.value;
            if (cat) {
                loadStaffTickets(`category=${encodeURIComponent(cat)}`);
            } else {
                loadStaffTickets();
            }
        });

        sortPriorityBtn.addEventListener('click', () => {
            loadStaffTickets('sorted=priority');
            showToast('Tickets sorted by Priority rank (HIGH to LOW, FIFO tiebreak)', 'info');
        });

        resetFiltersBtn.addEventListener('click', () => {
            staffSearchInput.value = '';
            staffCategoryFilter.value = '';
            loadStaffTickets();
        });

        // Modal buttons
        cancelCloseBtn.addEventListener('click', hideCloseModal);
        modalCancelBtn.addEventListener('click', hideCloseModal);
        modalConfirmCloseBtn.addEventListener('click', handleConfirmClose);
    }

    async function searchTicketById(id) {
        try {
            const res = await fetch(`/api/tickets/${id}`);
            if (!res.ok) {
                const err = await res.json();
                throw new Error(err.error || 'Ticket not found');
            }
            const ticket = await res.json();
            renderStaffTicketsTable([ticket]);
        } catch (error) {
            staffTicketsTableBody.innerHTML = `
                <tr>
                    <td colspan="8" class="text-center text-danger">${error.message}</td>
                </tr>
            `;
        }
    }

    // ================= UI HELPERS =================

    function renderPriorityBadge(priority) {
        const p = (priority || '').toUpperCase();
        if (p === 'HIGH') return `<span class="priority-badge high">HIGH</span>`;
        if (p === 'MEDIUM') return `<span class="priority-badge medium">MEDIUM</span>`;
        return `<span class="priority-badge low">LOW</span>`;
    }

    function renderStatusBadge(status) {
        const s = (status || '').toUpperCase();
        if (s === 'OPEN') return `<span class="status-badge open">&bull; OPEN</span>`;
        if (s === 'IN_PROGRESS') return `<span class="status-badge in_progress">&bull; IN PROGRESS</span>`;
        return `<span class="status-badge closed">&bull; CLOSED</span>`;
    }

    function escapeHtml(str) {
        if (!str) return '';
        return String(str)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#039;');
    }

    function showToast(message, type = 'success') {
        const container = document.getElementById('toast-container');
        const toast = document.createElement('div');
        toast.className = `toast ${type}`;
        toast.textContent = message;

        container.appendChild(toast);

        setTimeout(() => {
            toast.style.opacity = '0';
            toast.style.transform = 'translateY(10px)';
            toast.style.transition = 'all 0.25s ease';
            setTimeout(() => toast.remove(), 250);
        }, 4000);
    }

    // Start application
    initApp();
});
