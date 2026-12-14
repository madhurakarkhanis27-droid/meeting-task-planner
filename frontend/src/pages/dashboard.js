
import { logout } from '../services/authService.js'
import {
  getProjects,
  getMyProjects
} from '../services/projectService.js'
import { getMyTasks, getProjectTasks } from '../services/taskService.js'
import { getMyMeetings } from '../services/meetingService.js'
import { getUnreadNotificationCount } from '../services/notificationService.js'
import { renderMyTasks } from './myTasks.js'
import { renderMeetings } from './meetings.js'
import { renderTeams } from './team.js'
import { renderNotifications } from './notifications.js'
import { renderProjectDetails } from './projectDetails.js'
import { escapeHtml } from '../utils/html.js'
import {
  getEmployeeWorkload,
  getWorkloadRisk,
  getAiServiceHealth,
  predictProjectRisk,
  predictDeadline,
  getRuleBasedEmployeeRecommendations
} from '../services/aiService.js'
import { getSpringWorkloadInsights } from '../services/workloadService.js'
import { getSpringRuleBasedEmployeeRecommendations } from '../services/recommendationFallbackService.js'

const roleOf = user => String(user.role || '').replace(/^ROLE_/, '').toUpperCase()
export function renderDashboard(user) {
  const userName = escapeHtml(user.name || 'User')
  const userRole = escapeHtml(user.role || 'USER')
  const isProjectManager = roleOf(user) === 'PROJECT_MANAGER'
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
          ${isProjectManager ? '<a href="#" class="nav-item" id="aiToolsNav">AI/ML Tools</a>' : ''}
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

          ${isProjectManager ? `
          <section class="recent-projects ai-insights" aria-labelledby="aiInsightsTitle">
            <div class="section-heading">
              <h2 id="aiInsightsTitle">Team workload insights</h2>
              <p>Current assignment counts and workload risk for your planning decisions.</p>
            </div>
            <div id="workloadInsights" aria-live="polite"><p>Loading workload insights…</p></div>
          </section>` : ''}

          ${isProjectManager ? `
          <section class="recent-projects ai-tools" id="aiToolsSection" aria-labelledby="aiToolsTitle">
            <div class="section-heading">
              <h2 id="aiToolsTitle">Try AI/ML services</h2>
              <p>Run each available service directly. Employee recommendations use rule-based matching.</p>
              <p class="ai-service-status" id="aiServiceStatus" role="status">To run all five tools, start FastAPI from ai-ml-service and configure its MySQL connection.</p>
            </div>
            <div class="ai-tools-grid">
              <article class="ai-tool-card"><h3>Employee workload</h3><p>Review assignment counts and workload levels.</p><button id="runEmployeeWorkload" class="primary-action" type="button">Analyze workload</button><div id="employeeWorkloadResult" class="ai-tool-result" aria-live="polite"></div></article>
              <article class="ai-tool-card"><h3>Workload risk</h3><p>See rules-based risk scores from current assignments.</p><button id="runWorkloadRisk" class="primary-action" type="button">Analyze risk</button><div id="workloadRiskResult" class="ai-tool-result" aria-live="polite"></div></article>
              <article class="ai-tool-card"><h3>Project risk prediction</h3><p>Estimate risk from a project's task status and progress.</p><label>Project<select id="aiRiskProject"><option value="">Loading your projects…</option></select></label><button id="runProjectRisk" class="primary-action" type="button">Predict project risk</button><div id="projectRiskToolResult" class="ai-tool-result" aria-live="polite"></div></article>
              <article class="ai-tool-card"><h3>Deadline prediction</h3><form id="aiDeadlineForm" class="ai-form"><label>Task priority<select name="task_priority"><option>LOW</option><option selected>MEDIUM</option><option>HIGH</option><option>URGENT</option></select></label><label>Department<input name="department" value="${escapeHtml(user.department || 'GENERAL')}" required></label><label>Project priority<select name="project_priority"><option>LOW</option><option selected>MEDIUM</option><option>HIGH</option><option>URGENT</option></select></label><label>Planned duration (days)<input name="planned_duration_days" type="number" min="1" value="7" required></label><button class="primary-action" type="submit">Predict deadline</button><p id="deadlineToolResult" class="ai-tool-result" aria-live="polite"></p></form></article>
              <article class="ai-tool-card"><h3>Employee recommendation</h3><p>Ranks employees by skill match, experience, and workload.</p><form id="aiRecommendationForm" class="ai-form"><label>Required skills (comma separated)<input name="required_skills" placeholder="Java, SQL, testing" required></label><button class="primary-action" type="submit">Recommend employees</button><div id="employeeRecommendationResult" class="ai-tool-result" aria-live="polite"></div></form></article>
            </div>
          </section>` : ''}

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

  if (isProjectManager) {
    void (async () => {
      const container = document.querySelector('#workloadInsights')
      let usingBackendFallback = false
      try {
        let workloads
        let risks
        try {
          const insights = await Promise.all([getEmployeeWorkload(), getWorkloadRisk()])
          workloads = insights[0]
          risks = insights[1]
        } catch (aiError) {
          workloads = await getSpringWorkloadInsights()
          risks = workloads.map(row => ({ user_id: row.user_id, risk_level: row.risk_level }))
          usingBackendFallback = true
          console.warn('FastAPI workload insights unavailable; using the Spring workload summary.', aiError)
        }
        const riskByUser = new Map(risks.map(row => [Number(row.user_id), row]))
        if (!workloads.length) {
          container.innerHTML = '<p class="empty-state">No employee workload data is available.</p>'
          return
        }
        const insightNote = usingBackendFallback
          ? 'FastAPI is unavailable; showing Spring workload data with rules-based risk.'
          : 'Workload risk is a rules-based indicator calculated from active, pending, and overdue assignments.'
        container.innerHTML = `<div class="ai-table-wrap"><table class="ai-table"><thead><tr><th>Employee</th><th>Active</th><th>Pending</th><th>In progress</th><th>Overdue</th><th>Workload</th><th>Risk</th></tr></thead><tbody>${workloads.map(row => {
          const risk = riskByUser.get(Number(row.user_id))
          const employeeLabel = row.employee_name || `User #${Number(row.user_id)}`
          return `<tr><th scope="row">${escapeHtml(employeeLabel)}</th><td>${Number(row.active_work) || 0}</td><td>${Number(row.pending_assignments) || 0}</td><td>${Number(row.in_progress_assignments) || 0}</td><td>${Number(row.overdue_assignments) || 0}</td><td>${escapeHtml(row.workload_level || '—')}</td><td><span class="risk-badge risk-${escapeHtml(String(risk?.risk_level || 'unknown').toLowerCase())}">${escapeHtml(risk?.risk_level || 'Unavailable')}</span></td></tr>`
        }).join('')}</tbody></table></div><p class="ai-note">${escapeHtml(insightNote)}</p>`
      } catch (error) {
        container.innerHTML = `<p class="project-load-error">Workload insights are unavailable: ${escapeHtml(error.message)}</p>`
      }
    })()

    const aiServiceHint = 'FastAPI is unreachable. Start the AI/ML service at the configured VITE_AI_API_BASE_URL (default: http://localhost:8001) to run this tool.'
    async function runAiTool(button, output, action) {
      button.disabled = true
      output.textContent = 'Running…'
      try {
        await action(output)
      } catch (error) {
        if (error.message === 'Failed to fetch') output.textContent = aiServiceHint
        else if (error.message.includes('Access denied for user')) {
          output.textContent = 'FastAPI is running, but its MySQL credentials are missing or incorrect. Configure DB_HOST, DB_PORT, DB_USER, DB_PASSWORD, and DB_NAME in ai-ml-service/.env.'
        } else output.textContent = error.message
      } finally {
        button.disabled = false
      }
    }

    const aiServiceStatus = document.querySelector('#aiServiceStatus')
    void getAiServiceHealth().then(() => {
      aiServiceStatus.textContent = 'FastAPI is connected. Workload, risk, and recommendations fall back to Spring data if FastAPI cannot reach MySQL.'
    }).catch(() => {
      aiServiceStatus.textContent = 'FastAPI is offline. Workload, risk, and recommendations can use Spring fallback; project and deadline predictions need FastAPI.'
    })

    document.querySelector('#runEmployeeWorkload').addEventListener('click', event => {
      const output = document.querySelector('#employeeWorkloadResult')
      void runAiTool(event.currentTarget, output, async target => {
        let rows
        let source = ''
        try { rows = await getEmployeeWorkload() }
        catch { rows = await getSpringWorkloadInsights(); source = 'Spring fallback · ' }
        target.innerHTML = rows.length
          ? `${source ? `<p>${source}</p>` : ''}<ul>${rows.map(row => `<li>${escapeHtml(row.employee_name || `User #${Number(row.user_id)}`)} · ${Number(row.active_work) || 0} active · ${escapeHtml(row.workload_level || '—')}</li>`).join('')}</ul>`
          : 'No employee workload data.'
      })
    })

    document.querySelector('#runWorkloadRisk').addEventListener('click', event => {
      const output = document.querySelector('#workloadRiskResult')
      void runAiTool(event.currentTarget, output, async target => {
        let rows
        let source = ''
        try { rows = await getWorkloadRisk() }
        catch { rows = await getSpringWorkloadInsights(); source = 'Spring fallback · ' }
        target.innerHTML = rows.length
          ? `${source ? `<p>${source}</p>` : ''}<ul>${rows.map(row => `<li>${escapeHtml(row.employee_name || `User #${Number(row.user_id)}`)} · ${escapeHtml(row.risk_level || '—')} (${Number(row.risk_score) || 0}/100)</li>`).join('')}</ul>`
          : 'No workload risk data.'
      })
    })

    const projectSelect = document.querySelector('#aiRiskProject')
    let projectsForAi = []
    void getMyProjects(user.id).then(projects => {
      projectsForAi = projects
      projectSelect.innerHTML = projects.length
        ? `<option value="">Select a project</option>${projects.map(project => `<option value="${Number(project.id)}">${escapeHtml(project.name)}</option>`).join('')}`
        : '<option value="">No assigned projects available</option>'
    }).catch(error => {
      projectSelect.innerHTML = '<option value="">Could not load projects</option>'
      document.querySelector('#projectRiskToolResult').textContent = error.message
    })

    document.querySelector('#runProjectRisk').addEventListener('click', event => {
      const output = document.querySelector('#projectRiskToolResult')
      void runAiTool(event.currentTarget, output, async target => {
        const project = projectsForAi.find(row => Number(row.id) === Number(projectSelect.value))
        if (!project) throw new Error('Select one of your projects first.')
        const tasks = await getProjectTasks(project.id)
        const total = tasks.length
        const completed = tasks.filter(task => ['COMPLETED', 'CLOSED'].includes(task.status)).length
        const inProgress = tasks.filter(task => task.status === 'IN_PROGRESS').length
        const pending = tasks.filter(task => task.status === 'PENDING').length
        const today = new Date().toISOString().slice(0, 10)
        const overdue = tasks.filter(task => task.status === 'OVERDUE' || (task.deadline && task.deadline < today && !['COMPLETED', 'CLOSED'].includes(task.status))).length
        const averageProgress = total ? tasks.reduce((sum, task) => sum + (Number(task.progress) || 0), 0) / total : 0
        const result = await predictProjectRisk({ project_priority: project.priority || 'MEDIUM', total_tasks: total, completed_tasks: completed, in_progress_tasks: inProgress, pending_tasks: pending, overdue_tasks: overdue, average_progress: averageProgress, average_delay_days: 0, has_delay_history: 0 })
        target.textContent = `${project.name}: ${result.project_risk} risk. ${result.note || ''}`
      })
    })

    document.querySelector('#aiDeadlineForm').addEventListener('submit', event => {
      event.preventDefault()
      const form = event.currentTarget
      const output = document.querySelector('#deadlineToolResult')
      const data = new FormData(form)
      void runAiTool(form.querySelector('button[type="submit"]'), output, async target => {
        const result = await predictDeadline({
          task_priority: data.get('task_priority'),
          department: data.get('department').trim(),
          project_priority: data.get('project_priority'),
          planned_duration_days: Number(data.get('planned_duration_days'))
        })
        target.textContent = `Estimated completion: ${result.predicted_completion_days} days (planned: ${result.planned_duration_days} days).`
      })
    })

    document.querySelector('#aiRecommendationForm').addEventListener('submit', event => {
      event.preventDefault()
      const form = event.currentTarget
      const output = document.querySelector('#employeeRecommendationResult')
      const skills = new FormData(form).get('required_skills').split(',').map(skill => skill.trim()).filter(Boolean)
      void runAiTool(form.querySelector('button[type="submit"]'), output, async target => {
        if (!skills.length) throw new Error('Enter at least one required skill.')
        let result
        let usingSpringRules = false
        try { result = await getRuleBasedEmployeeRecommendations(skills) }
        catch { result = await getSpringRuleBasedEmployeeRecommendations(skills); usingSpringRules = true }
        const rows = result.recommendations || []
        target.innerHTML = rows.length
          ? `${usingSpringRules ? '<p>Spring fallback · rule-based ranking</p>' : ''}<ul>${rows.map(row => `<li><strong>${escapeHtml(row.employee_name)}</strong> · ${Number(row.recommendation_score)}% match · ${escapeHtml((row.matched_skills || []).join(', '))}</li>`).join('')}</ul>`
          : 'No matching employees found.'
      })
    })
  }
  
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
if (isProjectManager) document.querySelector('#aiToolsNav').addEventListener('click', event => {
  event.preventDefault()
  document.querySelector('#aiToolsSection')?.scrollIntoView({ behavior: 'smooth' })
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
