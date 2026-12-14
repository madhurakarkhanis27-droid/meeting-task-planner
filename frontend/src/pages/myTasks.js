
import { getMyTasks } from '../services/taskService.js'
import { escapeHtml } from '../utils/html.js'

export async function renderMyTasks(user, onBack) {
  const userName = escapeHtml(user.name || 'User')
  const userRole = escapeHtml(user.role || 'USER')
  document.querySelector('#app').innerHTML = `
    <main class="dashboard-container">
      <div class="dashboard-main">
        <header class="dashboard-header">
          <h1>My Tasks</h1>
          <div>
            <span>Welcome, ${userName}</span>
            <button id="backButton">Back to Dashboard</button>
          </div>
        </header>

        <section class="dashboard-content">
          <div class="dashboard-welcome">
            <div>
              <h2>My Assigned Tasks</h2>
              <p>View and track your assigned tasks.</p>
            </div>
            <span class="role-badge">${userRole}</span>
          </div>

          <div class="task-filters">
            <button class="task-filter active" data-status="ALL">All</button>
            <button class="task-filter" data-status="PENDING">Pending</button>
            <button class="task-filter" data-status="IN_PROGRESS">In Progress</button>
            <button class="task-filter" data-status="COMPLETED">Completed</button>
            <button class="task-filter" data-status="OVERDUE">Overdue</button>
            <button class="task-filter" data-status="CLOSED">Closed</button>
          </div>

          <div id="tasksList">Loading your tasks...</div>
        </section>
      </div>
    </main>
  `

  document.querySelector('#backButton').addEventListener('click', onBack)

  const tasksList = document.querySelector('#tasksList')
  const filterButtons = document.querySelectorAll('.task-filter')

  let allTasks = []

  function displayTasks(status) {
    const filteredTasks = status === 'ALL'
      ? allTasks
      : allTasks.filter(task => task.status === status)

    filterButtons.forEach(button => {
      button.classList.toggle(
        'active',
        button.dataset.status === status
      )
    })

    if (filteredTasks.length === 0) {
      tasksList.textContent = 'No tasks found for this status.'
      return
    }

    tasksList.innerHTML = filteredTasks.map(task => `
      <div class="task-card">
        <h3>${escapeHtml(task.title || 'Untitled Task')}</h3>
        <p>${escapeHtml(task.description || 'No description available')}</p>
        <p><strong>Project:</strong> ${escapeHtml(task.projectName || 'Not specified')}</p>
        <p><strong>Priority:</strong> ${escapeHtml(task.priority || 'Not specified')}</p>
        <p><strong>Deadline:</strong> ${escapeHtml(task.deadline || 'Not specified')}</p>
        <p><strong>Status:</strong> ${escapeHtml(task.status || 'Not specified')}</p>
        <p><strong>Progress:</strong> ${task.progress ?? 0}%</p>

        <div class="task-progress">
          <div class="task-progress-fill"
            style="width: ${Math.min(100, Math.max(0, Number(task.progress) || 0))}%">
          </div>
        </div>
      </div>
    `).join('')
  }

  try {
    const taskData = await getMyTasks(user.id)
    allTasks = taskData.content || []

    displayTasks('ALL')
  } catch (error) {
    tasksList.textContent = error.message || 'Unable to load your tasks.'
    console.warn('Error loading tasks:', error)
  }

  filterButtons.forEach(button => {
    button.addEventListener('click', () => {
      displayTasks(button.dataset.status)
    })
  })
}
