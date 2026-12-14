import {
  getNotifications,
  getUnreadNotificationCount,
  markNotificationAsRead,
  markAllNotificationsAsRead
} from '../services/notificationService.js'
import { escapeHtml } from '../utils/html.js'

export async function renderNotifications(user, onBack) {
  const userName = escapeHtml(user.name || 'User')
  document.querySelector('#app').innerHTML = `
    <main class="dashboard-container">
      <div class="dashboard-main">
        <header class="dashboard-header">
          <h1>Notifications</h1>
          <div>
            <span>Welcome, ${userName}</span>
            <button id="backButton" type="button">Back to Dashboard</button>
          </div>
        </header>

        <section class="dashboard-content">
          <div class="dashboard-welcome">
            <div>
              <h2>Your Notifications</h2>
              <p>Updates about tasks and meetings assigned to you.</p>
            </div>
            <span class="role-badge" id="unreadCount">Unread: —</span>
          </div>

          <div class="notification-toolbar">
            <div class="notification-filters" aria-label="Filter notifications">
              <button class="notification-filter active" type="button" data-filter="all">All</button>
              <button class="notification-filter" type="button" data-filter="unread">Unread</button>
              <button class="notification-filter" type="button" data-filter="read">Read</button>
            </div>
            <button class="notification-mark-all" id="markAllRead" type="button" disabled>
              Mark all as read
            </button>
          </div>

          <p class="notification-filter-note">
            Filters apply to the notifications on the current page.
          </p>
          <p class="notification-message" id="notificationMessage" aria-live="polite"></p>
          <div id="notificationsList" aria-live="polite">Loading notifications...</div>
          <div class="notification-pagination">
            <button id="previousPage" type="button" disabled>Previous</button>
            <span id="pageSummary">Page 1</span>
            <button id="nextPage" type="button" disabled>Next</button>
          </div>
        </section>
      </div>
    </main>
  `

  const pageSize = 20
  let currentPage = 0
  let currentFilter = 'all'
  let pageData = { content: [], totalPages: 0, totalElements: 0 }
  let unreadCount = 0

  const list = document.querySelector('#notificationsList')
  const message = document.querySelector('#notificationMessage')
  const unreadBadge = document.querySelector('#unreadCount')
  const markAllButton = document.querySelector('#markAllRead')
  const filterButtons = document.querySelectorAll('.notification-filter')

  document.querySelector('#backButton').addEventListener('click', onBack)

  function isRead(notification) {
    return Boolean(notification.read ?? notification.isRead ?? notification.is_read)
  }

  function formatDate(value) {
    if (!value) return 'Date not available'
    const date = new Date(value)
    return Number.isNaN(date.getTime())
      ? value
      : new Intl.DateTimeFormat(undefined, {
          dateStyle: 'medium',
          timeStyle: 'short'
        }).format(date)
  }

  function displayNotifications() {
    filterButtons.forEach(button => {
      button.classList.toggle('active', button.dataset.filter === currentFilter)
    })

    const notifications = (pageData.content || []).filter(notification => {
      if (currentFilter === 'unread') return !isRead(notification)
      if (currentFilter === 'read') return isRead(notification)
      return true
    })

    unreadBadge.textContent = `Unread: ${unreadCount}`
    markAllButton.disabled = unreadCount === 0

    if (!notifications.length) {
      list.innerHTML = `<p class="notification-empty">
        ${pageData.content?.length
          ? 'No notifications match this filter on the current page.'
          : 'You do not have any notifications yet.'}
      </p>`
      bindReadButtons()
      return
    }

    list.innerHTML = notifications.map(notification => {
      const read = isRead(notification)
      return `
        <article class="notification-card ${read ? 'is-read' : 'is-unread'}">
          <div class="notification-card-heading">
            <div>
              <span class="notification-type">${escapeHtml(notification.type || 'UPDATE')}</span>
              <h3>${escapeHtml(notification.title || 'Notification')}</h3>
            </div>
            <span class="notification-status">${read ? 'Read' : 'Unread'}</span>
          </div>
          <p class="notification-body">${escapeHtml(notification.message || '')}</p>
          <div class="notification-card-footer">
            <time>${escapeHtml(formatDate(notification.createdAt))}</time>
            ${read ? '' : `
              <button class="notification-read-button" type="button"
                data-notification-id="${escapeHtml(notification.id)}">
                Mark as read
              </button>
            `}
          </div>
        </article>
      `
    }).join('')

    bindReadButtons()
  }

  function bindReadButtons() {
    document.querySelectorAll('[data-notification-id]').forEach(button => {
      button.addEventListener('click', async () => {
        button.disabled = true
        message.textContent = ''
        try {
          await markNotificationAsRead(button.dataset.notificationId)
          await loadPage(currentPage)
        } catch (error) {
          message.textContent = error.message
          button.disabled = false
        }
      })
    })
  }

  async function loadPage(page) {
    list.textContent = 'Loading notifications...'
    message.textContent = ''
    try {
      const [notifications, count] = await Promise.all([
        getNotifications(page, pageSize),
        getUnreadNotificationCount()
      ])
      pageData = notifications
      currentPage = notifications.page ?? page
      unreadCount = count

      const totalPages = Number(notifications.totalPages) || 0
      document.querySelector('#pageSummary').textContent = totalPages
        ? `Page ${currentPage + 1} of ${totalPages}`
        : 'Page 1 of 1'
      document.querySelector('#previousPage').disabled = currentPage <= 0
      document.querySelector('#nextPage').disabled =
        totalPages === 0 || currentPage >= totalPages - 1

      displayNotifications()
    } catch (error) {
      list.textContent = 'Unable to load notifications.'
      message.textContent = error.message
      console.warn('Error loading notifications:', error)
    }
  }

  filterButtons.forEach(button => {
    button.addEventListener('click', () => {
      currentFilter = button.dataset.filter
      displayNotifications()
    })
  })

  document.querySelector('#previousPage').addEventListener('click', () => {
    if (currentPage > 0) loadPage(currentPage - 1)
  })

  document.querySelector('#nextPage').addEventListener('click', () => {
    if (currentPage < (Number(pageData.totalPages) || 0) - 1) {
      loadPage(currentPage + 1)
    }
  })

  markAllButton.addEventListener('click', async () => {
    markAllButton.disabled = true
    message.textContent = ''
    try {
      await markAllNotificationsAsRead()
      await loadPage(currentPage)
    } catch (error) {
      message.textContent = error.message
      markAllButton.disabled = unreadCount === 0
    }
  })

  await loadPage(0)
}
