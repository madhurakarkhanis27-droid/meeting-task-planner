
import { logout } from '../services/authService.js'
import {
  getProjects,
  getMyProjects
} from '../services/projectService.js'
import { getMyTasks } from '../services/taskService.js'
import { getMyMeetings } from '../services/meetingService.js'
import { getUnreadNotificationCount } from '../services/notificationService.js'
import { renderMyTasks } from './myTasks.js'
import { renderMeetings } from './meetings.js'
import { renderTeams } from './team.js'
import { renderNotifications } from './notifications.js'
import { renderProjectDetails } from './projectDetails.js'
import { escapeHtml } from '../utils/html.js'
export function renderDashboard(user) {
  const userName = escapeHtml(user.name || 'User')
  const userRole = escapeHtml(user.role || 'USER')
  document.querySelector('#app').innerHTML = `
    <main class="dashboard-container">

      <aside class="sidebar">
        <div class="sidebar-brand">
          <div class="sidebar-logo">M</div>
          <h2>Task Planner</h2>
        </div>

        <nav class="sidebar-nav">
          <a href="#" class="nav-item active">Overview</a>
          <a href="#" class="nav-item" id="projectsNav">Projects</a>
          <a href="#" class="nav-item" id="myTasksNav">My Tasks</a>
         <a href="#" class="nav-item" id="meetingsNav">Meetings</a>
         <a href="#" class="nav-item" id="teamsNav">Team</a>
          <a href="#" class="nav-item" id="notificationsNav">Notifications</a>
        </nav>

        <div class="sidebar-footer">
          <span>${userName}</span>
          <small>${userRole}</small>
        </div>
      </aside>

      <div class="dashboard-main">

        <header class="dashboard-header">
          <h1>Meeting & Task Planner</h1>
          <div>
            <span>Welcome, ${userName}</span>
            <button id="logoutButton">Logout</button>
          </div>
        </header>

        <section class="dashboard-content">

          <div class="dashboard-welcome">
            <div>
              <h2>Dashboard Overview</h2>
              <p>Here's an overview of your workspace.</p>
            </div>
            <span class="role-badge">${userRole}</span>
          </div>

          <!-- Dashboard Cards -->
          <div class="dashboard-cards">

            <div class="dashboard-card">
              <h3>Company Projects</h3>
              <p class="card-value" id="projectsCount">Loading...</p>
              <span>Projects across the company</span>
            </div>

            <div class="dashboard-card">
              <h3>My Projects</h3>
              <p class="card-value" id="myProjectsCount">Loading...</p>
              <span>Projects assigned to you</span>
            </div>

            <div class="dashboard-card">
              <h3>My Tasks</h3>
              <p class="card-value" id="myTasksCount">Loading...</p>
              <span>Tasks assigned to you</span>
            </div>

            <div class="dashboard-card">
              <h3>Meetings</h3>
              <p class="card-value" id="meetingsCount">Loading...</p>
              <span>Meetings assigned to you</span>
              <button class="dashboard-card-link" id="meetingsCardLink" type="button">
                View meetings
              </button>
            </div>

            <div class="dashboard-card">
              <h3>Notifications</h3>
              <p class="card-value" id="notificationsCount">Loading...</p>
              <span>Unread notifications</span>
              <button class="dashboard-card-link" id="notificationsCardLink" type="button">
                View notifications
              </button>
            </div>

          </div>

          <!-- Projects Section with Tabs -->
          <section class="recent-projects">

            <div class="section-heading">
              <div>
                <h2>Projects</h2>
                <p>View company projects and your assigned projects.</p>
              </div>
            </div>

            <div class="project-tabs">
              <button
                class="project-tab active"
                id="companyProjectsTab"
                type="button">
                Company Projects
              </button>

              <button
                class="project-tab"
                id="myProjectsTab"
                type="button">
                My Projects
              </button>
            </div>

            <div id="projectTabContent">
              Loading projects...
            </div>

          </section>

        </section>
      </div>
    </main>
  `

  // Load total company project count
  async function loadProjects() {
    const projectsCount = document.querySelector('#projectsCount')

    try {
      const projects = await getProjects()
      projectsCount.textContent = projects.length
    } catch (error) {
      projectsCount.textContent = '—'
      projectsCount.title = error.message
      console.warn('Error loading company projects:', error)
    }
  }

  loadProjects()

  // Load projects assigned to the logged-in user
  async function loadMyProjects() {
    const myProjectsCount = document.querySelector('#myProjectsCount')

    try {
      const projects = await getMyProjects(user.id)
      myProjectsCount.textContent = projects.length
    } catch (error) {
      myProjectsCount.textContent = '—'
      myProjectsCount.title = error.message
      console.warn('Error loading my projects:', error)
    }
  }

  loadMyProjects()

  // Sort projects by nearest deadline
  function sortProjectsByDeadline(projects) {
    return projects.sort((a, b) => {
      if (!a.endDate && !b.endDate) return 0
      if (!a.endDate) return 1
      if (!b.endDate) return -1

      return new Date(a.endDate) - new Date(b.endDate)
    })
  }

  // Load projects based on the selected tab
  async function loadProjectTab(type) {
    const content = document.querySelector('#projectTabContent')

    content.textContent = 'Loading projects...'

    try {
      const projects = type === 'company'
        ? await getProjects()
        : await getMyProjects(user.id)

      // Display only in-progress projects
      const inProgressProjects = sortProjectsByDeadline(
        projects.filter(project => project.status === 'IN_PROGRESS')
      )

      if (!inProgressProjects.length) {
        content.textContent = 'No in-progress projects found.'
        return
      }

      content.innerHTML = inProgressProjects.map(project => `
        <button class="project-list-item project-open-button" type="button" data-project-id="${Number(project.id)}">
          <div>
            <h3>${escapeHtml(project.name)}</h3>

            <p>
              ${escapeHtml(project.description || 'No description available')}
            </p>

            <small>
              Deadline: ${escapeHtml(project.endDate || 'Not specified')}
            </small>
          </div>

          <span class="project-status">
            ${escapeHtml(project.status)}
          </span>
          <span aria-hidden="true" class="project-open-arrow">View details →</span>
        </button>
      `).join('')

      content.querySelectorAll('[data-project-id]').forEach(button => {
        button.addEventListener('click', () => {
          renderProjectDetails(user, Number(button.dataset.projectId), () => renderDashboard(user))
        })
      })

    } catch (error) {
      content.textContent = error.message
      console.warn('Error loading projects:', error)
    }
  }

  // Tab switching
  const companyTab = document.querySelector('#companyProjectsTab')
  const myTab = document.querySelector('#myProjectsTab')

  companyTab.addEventListener('click', () => {
    companyTab.classList.add('active')
    myTab.classList.remove('active')

    loadProjectTab('company')
  })

  myTab.addEventListener('click', () => {
    myTab.classList.add('active')
    companyTab.classList.remove('active')

    loadProjectTab('mine')
  })

  // Show company projects by default
  loadProjectTab('company')

  // Load tasks assigned to the logged-in user
  async function loadMyTasks() {
    const tasksCount = document.querySelector('#myTasksCount')

    try {
      const taskData = await getMyTasks(user.id)
      tasksCount.textContent = taskData.totalElements
    } catch (error) {
      tasksCount.textContent = '—'
      tasksCount.title = error.message
      console.warn('Error loading tasks:', error)
    }
  }

  loadMyTasks()

  async function loadMeetingsCount() {
    const count = document.querySelector('#meetingsCount')
    try {
      const result = await getMyMeetings(user.id)
      count.textContent = result.totalElements ?? result.content?.length ?? 0
    } catch (error) {
      count.textContent = '—'
      count.title = error.message
      console.warn('Error loading meeting count:', error)
    }
  }

  loadMeetingsCount()

  async function loadNotificationsCount() {
    const count = document.querySelector('#notificationsCount')
    try {
      count.textContent = await getUnreadNotificationCount()
    } catch (error) {
      count.textContent = '—'
      count.title = error.message
      console.warn('Error loading notification count:', error)
    }
  }

  loadNotificationsCount()
  
   // Navigate to My Tasks page
document.querySelector('#myTasksNav').addEventListener('click', (event) => {
  event.preventDefault()
  renderMyTasks(user, () => renderDashboard(user))
})
document.querySelector('#meetingsNav').addEventListener('click', (event) => {
  event.preventDefault()
  renderMeetings(user, () => renderDashboard(user))
})
document.querySelector('#meetingsCardLink').addEventListener('click', () => {
  renderMeetings(user, () => renderDashboard(user))
})
document.querySelector('#teamsNav').addEventListener('click', (event) => {
  event.preventDefault()
  renderTeams(user, () => renderDashboard(user))
})
document.querySelector('#notificationsNav').addEventListener('click', (event) => {
  event.preventDefault()
  renderNotifications(user, () => renderDashboard(user))
})
document.querySelector('#notificationsCardLink').addEventListener('click', () => {
  renderNotifications(user, () => renderDashboard(user))
})
document.querySelector('#projectsNav').addEventListener('click', (event) => {
  event.preventDefault()
  document.querySelector('.recent-projects')?.scrollIntoView({ behavior: 'smooth' })
})
  // Logout functionality
  document.querySelector('#logoutButton').addEventListener(
    'click',
    async () => {
      const button = document.querySelector('#logoutButton')

      button.disabled = true
      button.textContent = 'Logging out...'

      try {
        await logout()
        window.location.reload()
      } catch (error) {
        alert(error.message)

        button.disabled = false
        button.textContent = 'Logout'
      }
    }
  )
}
