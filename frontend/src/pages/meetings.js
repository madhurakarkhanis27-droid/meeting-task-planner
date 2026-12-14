
import {
  getAllMeetings,
  getMyMeetings
} from '../services/meetingService.js'
import { escapeHtml, safeHttpUrl } from '../utils/html.js'

export async function renderMeetings(user, onBack) {
  const userName = escapeHtml(user.name || 'User')
  const userRole = escapeHtml(user.role || 'USER')
  document.querySelector('#app').innerHTML = `
    <main class="dashboard-container">
      <div class="dashboard-main">

        <header class="dashboard-header">
          <h1>Meetings</h1>
          <div>
            <span>Welcome, ${userName}</span>
            <button id="backButton">Back to Dashboard</button>
          </div>
        </header>

        <section class="dashboard-content">

          <div class="dashboard-welcome">
            <div>
              <h2>Meeting Management</h2>
              <p>View company meetings and your scheduled meetings.</p>
            </div>
            <span class="role-badge">${userRole}</span>
          </div>

         <div class="meeting-tabs" style="${String(user.role).replace('ROLE_', '') === 'ORGANIZER' ? '' : 'display:none;'}">
  <button class="meeting-tab active" data-scope="all">
    All Meetings
  </button>
  <button class="meeting-tab" data-scope="mine">
    My Meetings
  </button>
</div>

          <div class="meeting-filters">
            <button class="meeting-filter active" data-status="ALL">All</button>
            <button class="meeting-filter" data-status="PLANNED">Planned</button>
            <button class="meeting-filter" data-status="SCHEDULED">Scheduled</button>
            <button class="meeting-filter" data-status="ONGOING">Ongoing</button>
            <button class="meeting-filter" data-status="COMPLETED">Completed</button>
            <button class="meeting-filter" data-status="CANCELLED">Cancelled</button>
          </div>

          <div id="meetingsList">Loading meetings...</div>

        </section>
      </div>
    </main>
  `

  document.querySelector('#backButton')
    .addEventListener('click', onBack)

  const meetingsList = document.querySelector('#meetingsList')
  const scopeButtons = document.querySelectorAll('.meeting-tab')
  const filterButtons = document.querySelectorAll('.meeting-filter')

  let allMeetings = []
  let currentScope = 'all'
  let currentStatus = 'ALL'

  function displayMeetings() {
    let filteredMeetings = [...allMeetings]

    if (currentStatus !== 'ALL') {
      filteredMeetings = filteredMeetings.filter(
        meeting => meeting.status === currentStatus
      )
    }

    filteredMeetings.sort((a, b) => {
      return new Date(a.meetingDate) - new Date(b.meetingDate)
    })

    scopeButtons.forEach(button => {
      button.classList.toggle(
        'active',
        button.dataset.scope === currentScope
      )
    })

    filterButtons.forEach(button => {
      button.classList.toggle(
        'active',
        button.dataset.status === currentStatus
      )
    })

    if (filteredMeetings.length === 0) {
      meetingsList.innerHTML = '<p>No meetings found.</p>'
      return
    }

    meetingsList.innerHTML = filteredMeetings.map(meeting => {
      const meetingUrl = safeHttpUrl(meeting.meetingLink)
      return `
      <div class="meeting-card">

        <div class="meeting-card-header">
          <h3>${escapeHtml(meeting.title || 'Untitled Meeting')}</h3>
          <span class="meeting-status">
            ${escapeHtml(meeting.status || 'UNKNOWN')}
          </span>
        </div>

        <p><strong>Date:</strong> ${escapeHtml(meeting.meetingDate || 'Not specified')}</p>

        <p><strong>Time:</strong>
          ${escapeHtml(meeting.startTime || '--:--')} -
          ${escapeHtml(meeting.endTime || '--:--')}
        </p>

        <p><strong>Duration:</strong>
          ${escapeHtml(meeting.durationMinutes ?? 'Not specified')} minutes
        </p>

        <p><strong>Mode:</strong> ${escapeHtml(meeting.mode || 'Not specified')}</p>

        <p><strong>Department:</strong>
          ${escapeHtml(meeting.department || 'Not specified')}
        </p>

        <p><strong>Venue:</strong>
          ${escapeHtml(meeting.venue || 'Not specified')}
        </p>

        ${meetingUrl ? `
          <p>
            <strong>Meeting Link:</strong>
            <a href="${escapeHtml(meetingUrl)}" target="_blank"
               rel="noopener noreferrer">Join Meeting</a>
          </p>
        ` : ''}

        <p><strong>Agenda:</strong>
          ${escapeHtml(meeting.agenda || 'Not specified')}
        </p>

        <p><strong>Organizer:</strong>
          ${escapeHtml(meeting.createdBy || 'Not specified')}
        </p>

        <p><strong>Attendees:</strong>
          ${meeting.attendees?.length || 0}
        </p>

        <div class="meeting-attendees">
          ${(meeting.attendees || []).map(attendee => `
            <span class="attendee-name">${escapeHtml(attendee.name)}</span>
          `).join('')}
        </div>

      </div>
      `
    }).join('')
  }

  async function loadMeetings(scope) {
    currentScope = scope
    currentStatus = 'ALL'
    meetingsList.textContent = 'Loading meetings...'

    try {
      const result = scope === 'all'
        ? await getAllMeetings()
        : await getMyMeetings(user.id)

      allMeetings = result.content || []
      displayMeetings()

    } catch (error) {
      meetingsList.textContent = error.message || 'Unable to load meetings.'
      console.warn('Error loading meetings:', error)
    }
  }

  scopeButtons.forEach(button => {
    button.addEventListener('click', () => {
      loadMeetings(button.dataset.scope)
    })
  })

  filterButtons.forEach(button => {
    button.addEventListener('click', () => {
      currentStatus = button.dataset.status
      displayMeetings()
    })
  })

  const isOrganizer =
  String(user.role).replace('ROLE_', '') === 'ORGANIZER'

await loadMeetings(isOrganizer ? 'all' : 'mine')
}
