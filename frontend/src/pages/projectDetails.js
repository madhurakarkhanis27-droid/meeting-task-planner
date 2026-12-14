import { getProjectById, getProjectMembers } from '../services/projectService.js'
import { getProjectTasks, createProjectTask, updateProjectTask, deleteProjectTask, updateMyTaskProgress } from '../services/taskService.js'
import { getTeamById, getTeamMembers, getAllUsers, getProjectTeams } from '../services/teamService.js'
import { escapeHtml } from '../utils/html.js'
import { extractAssignedTeamIds, mapTeamMembersToPeople, resolveTeamLeadName } from '../utils/projectTeamMapping.js'
import { predictProjectRisk, predictDeadline, getRuleBasedEmployeeRecommendations } from '../services/aiService.js'

const h = value => escapeHtml(value ?? '')
const roleOf = user => String(user.role || '').replace(/^ROLE_/, '').toUpperCase()

export async function renderProjectDetails(user, projectId, onBack) {
  const app = document.querySelector('#app')
  app.innerHTML = `<main class="dashboard-container"><div class="dashboard-main"><header class="dashboard-header"><h1>Project Details</h1><button id="projectBack">Back to Projects</button></header><section class="dashboard-content"><p>Loading project overview…</p></section></div></main>`
  document.querySelector('#projectBack').addEventListener('click', onBack)

  let project
  try {
    project = await getProjectById(projectId)
  } catch (error) {
    app.querySelector('.dashboard-content').innerHTML = `<p class="project-load-error">${h(error.message || 'Unable to load the project.')}</p><button id="projectBack">Back to Projects</button>`
    document.querySelector('#projectBack').addEventListener('click', onBack)
    return
  }

  app.innerHTML = `
    <main class="dashboard-container project-detail-page">
      <div class="dashboard-main">
        <header class="dashboard-header"><h1>${h(project.name)}</h1><div><span>${h(user.name || 'User')}</span><button id="projectBack">Back to Projects</button></div></header>
        <section class="dashboard-content">
          <div class="project-detail-heading"><div><span class="project-status">${h(project.status)}</span><h2>${h(project.name)}</h2><p>${h(project.description || 'No description available.')}</p></div><div class="project-heading-actions"><span class="role-badge">${h(project.priority)} priority</span></div></div>
          <nav class="project-detail-tabs" aria-label="Project sections">
            <a class="project-detail-tab active" href="#overviewSection">Overview</a>
            <a class="project-detail-tab" href="#teamsSection">Assigned Teams</a>
            <a class="project-detail-tab" href="#membersSection">Team Members</a>
            <a class="project-detail-tab" href="#tasksSection">Project Tasks</a>
          </nav>
          <section class="project-detail-section" id="overviewSection">
            <div class="project-overview-grid">
              <article class="project-info-card"><h3>Project overview</h3><dl><div><dt>Project Manager</dt><dd id="projectManagerName">User #${Number(project.managerId)}</dd></div><div><dt>Start date</dt><dd>${h(project.startDate || 'Not specified')}</dd></div><div><dt>Deadline</dt><dd>${h(project.endDate || 'Not specified')}</dd></div><div><dt>Status</dt><dd>${h(project.status)}</dd></div><div><dt>Priority</dt><dd>${h(project.priority)}</dd></div></dl></article>
              <article class="project-info-card project-progress-card"><h3>Task completion</h3><strong id="projectCompletion">—</strong><div class="task-progress"><div id="projectCompletionBar" class="task-progress-fill" style="width:0%"></div></div><p id="projectCompletionSummary">Loading task progress…</p></article>
            </div>
            <p id="overviewError" class="form-feedback" role="status"></p>
            ${roleOf(user) === 'PROJECT_MANAGER' && Number(project.managerId) === Number(user.id) ? `
            <section class="project-ai-panel" aria-labelledby="projectAiTitle">
              <div class="section-heading"><h3 id="projectAiTitle">Planning insights</h3><p>Model outputs support planning and should be reviewed alongside project context.</p></div>
              <div class="ai-action-grid">
                <article class="project-info-card"><h4>Project risk estimate</h4><p>Uses this project's task status and progress summary.</p><button id="projectRiskButton" class="primary-action" type="button">Estimate project risk</button><p id="projectRiskResult" class="ai-result" aria-live="polite"></p></article>
                <article class="project-info-card"><h4>Task duration estimate</h4><form id="deadlinePredictionForm" class="ai-form"><label>Task priority<select name="task_priority"><option>LOW</option><option selected>MEDIUM</option><option>HIGH</option><option>URGENT</option></select></label><label>Department<input name="department" value="GENERAL" required></label><label>Planned duration (days)<input name="planned_duration_days" type="number" min="1" value="7" required></label><button class="primary-action" type="submit">Estimate duration</button><p class="ai-result" aria-live="polite"></p></form></article>
              </div>
            </section>` : ''}
          </section>
          <section class="project-detail-section" id="teamsSection"><h3>Assigned Teams</h3><div id="projectTeamsList" class="project-team-grid"><p>Loading assigned teams…</p></div><p id="teamsError" class="form-feedback" role="status"></p></section>
          <section class="project-detail-section" id="membersSection"><h3>Team Members</h3><div id="projectTeamMembersList" class="project-team-grid"><p>Loading team members…</p></div><p id="membersError" class="form-feedback" role="status"></p></section>
          <section class="project-detail-section" id="tasksSection">
            <div class="project-task-heading"><div><h3>Project tasks</h3><p>Every task for this project and the employees responsible for it.</p></div><div id="taskCreateAction"></div></div>
            <div id="createTaskContainer"></div>
            <div class="project-task-controls"><label>Filter by status<select id="taskStatusFilter"><option value="ALL">All statuses</option><option>PENDING</option><option>IN_PROGRESS</option><option>COMPLETED</option><option>CLOSED</option></select></label><label>Sort by<select id="taskSort"><option value="deadline">Deadline</option><option value="created">Created date</option><option value="priority">Priority</option><option value="title">Title</option></select></label></div>
            <div id="projectTaskList" class="project-task-list"><p>Loading project tasks…</p></div><p id="tasksError" class="form-feedback" role="status"></p>
          </section>
        </section>
      </div>
    </main>`

  document.querySelector('#projectBack').addEventListener('click', onBack)
  const role = roleOf(user)
  const privileged = ['ADMIN', 'ORGANIZER', 'COLLECTOR'].includes(role)
  const isManager = role === 'PROJECT_MANAGER' && Number(project.managerId) === Number(user.id)
  let users = []
  let projectMembers = []
  let tasks = []
  let assignedTeams = []
  let teamMemberRows = []
  let teamMemberRowsPromise
  let teamLoadError = null
  let userLoadError = null
  let membershipLoadError = null

  if (isManager) {
    document.querySelector('#projectRiskButton').addEventListener('click', async event => {
      const button = event.currentTarget
      const output = document.querySelector('#projectRiskResult')
      button.disabled = true
      output.textContent = 'Estimating project risk…'
      try {
        if (!tasks.length && !document.querySelector('#projectTaskList').textContent.includes('No tasks')) {
          await loadTaskData()
        }
        const total = tasks.length
        const completed = tasks.filter(task => ['COMPLETED', 'CLOSED'].includes(task.status)).length
        const inProgress = tasks.filter(task => task.status === 'IN_PROGRESS').length
        const pending = tasks.filter(task => task.status === 'PENDING').length
        const overdue = tasks.filter(task => task.status === 'OVERDUE' || (task.deadline && task.deadline < new Date().toISOString().slice(0, 10) && !['COMPLETED', 'CLOSED'].includes(task.status))).length
        const averageProgress = total ? tasks.reduce((sum, task) => sum + (Number(task.progress) || 0), 0) / total : 0
        const result = await predictProjectRisk({ project_priority: project.priority || 'MEDIUM', total_tasks: total, completed_tasks: completed, in_progress_tasks: inProgress, pending_tasks: pending, overdue_tasks: overdue, average_progress: averageProgress, average_delay_days: 0, has_delay_history: 0 })
        output.textContent = `${result.project_risk} risk · ${result.note || 'Prediction returned by the project risk model.'}`
      } catch (error) { output.textContent = error.message }
      finally { button.disabled = false }
    })

    document.querySelector('#deadlinePredictionForm').addEventListener('submit', async event => {
      event.preventDefault()
      const form = event.currentTarget
      const button = form.querySelector('button[type="submit"]')
      const output = form.querySelector('.ai-result')
      const data = new FormData(form)
      button.disabled = true
      output.textContent = 'Estimating duration…'
      try {
        const result = await predictDeadline({ task_priority: data.get('task_priority'), department: data.get('department').trim(), project_priority: project.priority || 'MEDIUM', planned_duration_days: Number(data.get('planned_duration_days')) })
        output.textContent = `Estimated completion: ${result.predicted_completion_days} days (planned: ${result.planned_duration_days} days).`
      } catch (error) { output.textContent = error.message }
      finally { button.disabled = false }
    })
  }

  function renderAssignedTeams() {
    const userMap = new Map(users.map(item => [Number(item.id), item]))
    document.querySelector('#projectTeamsList').innerHTML = assignedTeams.length
      ? assignedTeams.map(team => `<article class="project-team-card"><h4>${h(team.name)}</h4><p>${h(team.description || 'No team description.')}</p><p><strong>Team lead:</strong> ${h(resolveTeamLeadName(team, users))}${team.teamLeadUserId ? ` (#${Number(team.teamLeadUserId)})` : ''}</p></article>`).join('')
      : '<p class="empty-state">No teams assigned to this project</p>'
  }

  const teamsPromise = (async () => {
    const assignments = await getProjectTeams(projectId)
    const teamIds = extractAssignedTeamIds(assignments)
    return Promise.all(teamIds.map(teamId => getTeamById(teamId)))
  })()

  function loadProjectTeamMemberRows() {
    if (!teamMemberRowsPromise) {
      teamMemberRowsPromise = teamsPromise.then(teams =>
        Promise.all(teams.map(async team => ({
          team,
          members: await getTeamMembers(team.id)
        })))
      )
    }
    return teamMemberRowsPromise
  }

  // Each section owns its loading and error state so a failed request stays local.
  void (async () => {
    try {
      users = await getAllUsers()
      const manager = users.find(item => Number(item.id) === Number(project.managerId))
      if (manager) document.querySelector('#projectManagerName').textContent = manager.name
      if (assignedTeams.length) renderAssignedTeams()
    } catch (error) {
      userLoadError = error
      document.querySelector('#overviewError').textContent = `Manager name unavailable: ${error.message}`
    }
  })()

  void (async () => {
    try {
      assignedTeams = await teamsPromise
      renderAssignedTeams()
    } catch (error) {
      document.querySelector('#projectTeamsList').innerHTML = `<p class="project-load-error">${h(error.message || 'Unable to load assigned teams.')}</p>`
      document.querySelector('#teamsError').textContent = 'Assigned teams could not be loaded. Refresh the page or try again later.'
    }
  })()

  void (async () => {
    try {
      const teams = await teamsPromise
      if (!teams.length) {
        teamMemberRows = []
        document.querySelector('#projectTeamMembersList').innerHTML = '<p class="empty-state">No teams assigned to this project</p>'
        return
      }
      const [results, loadedUsers] = await Promise.all([
        loadProjectTeamMemberRows(),
        getAllUsers()
      ])
      users = loadedUsers
      teamMemberRows = results
      document.querySelector('#projectTeamMembersList').innerHTML = results.length
        ? results.map(({ team, members }) => {
          const leadName = resolveTeamLeadName(team, users)
          const leadItem = team.teamLeadUserId ? `<li>${h(leadName)} <small>#${Number(team.teamLeadUserId)} · Team Lead</small></li>` : ''
          const memberItems = mapTeamMembersToPeople(members, users).map(person => `<li>${h(person.name)} <small>#${person.id}</small></li>`).join('')
          return `<article class="project-team-card"><h4>${h(team.name)}</h4><ul>${leadItem}${memberItems}</ul>${!members.length ? '<p class="empty-state">No members assigned</p>' : ''}</article>`
        }).join('')
        : '<p class="empty-state">No teams assigned to this project</p>'
    } catch (error) {
      document.querySelector('#projectTeamMembersList').innerHTML = `<p class="project-load-error">${h(error.message || 'Unable to load team members.')}</p>`
      document.querySelector('#membersError').textContent = 'Team members could not be loaded. Refresh the page or try again later.'
    }
  })()

  const priorityRank = { URGENT: 0, HIGH: 1, MEDIUM: 2, LOW: 3 }
  let activeStatus = 'ALL'
  function renderTasks() {
    const list = document.querySelector('#projectTaskList')
    const sort = document.querySelector('#taskSort')?.value || 'deadline'
    const visible = tasks.filter(task => activeStatus === 'ALL' || task.status === activeStatus).slice().sort((a, b) => {
      if (sort === 'title') return String(a.title).localeCompare(String(b.title))
      if (sort === 'priority') return (priorityRank[a.priority] ?? 4) - (priorityRank[b.priority] ?? 4)
      if (sort === 'created') return String(b.createdAt || '').localeCompare(String(a.createdAt || ''))
      return String(a.deadline || '9999').localeCompare(String(b.deadline || '9999'))
    })
    list.innerHTML = visible.length ? visible.map(task => {
      const assigned = task.assignedUsers || []
      const teamsForTask = teamMemberRows.filter(({ members }) => members.some(member => assigned.some(person => Number(person.id) === Number(member.userId)))).map(row => row.team.name)
      const ownAssignment = assigned.find(person => Number(person.id) === Number(user.id))
      const isProjectMember = projectMembers.some(member => Number(member.userId) === Number(user.id))
      const canUpdateOwn = role === 'EMPLOYEE' && isProjectMember && ownAssignment
      const teamLeadTeams = role === 'TEAM_LEAD' ? assignedTeams.filter(team => Number(team.teamLeadUserId) === Number(user.id)) : []
      const canManage = privileged || (isManager && !teamLoadError) || teamLeadTeams.length > 0
      return `<article class="project-task-card"><div class="project-task-card-heading"><div><h4>${h(task.title || 'Untitled task')}</h4><p>${h(task.description || 'No description available.')}</p></div><span class="project-status">${h(task.status)}</span></div><div class="project-task-meta"><span><strong>Priority:</strong> ${h(task.priority)}</span><span><strong>Start:</strong> Not available</span><span><strong>Deadline:</strong> ${h(task.deadline || 'Not specified')}</span><span><strong>Progress:</strong> ${Number(task.progress) || 0}%</span><span><strong>Created:</strong> ${h(task.createdAt ? new Date(task.createdAt).toLocaleDateString() : 'Not available')}</span><span><strong>Team:</strong> ${h(teamsForTask.join(', ') || 'Not specified')}</span></div><div class="task-progress"><div class="task-progress-fill" style="width:${Math.min(100, Math.max(0, Number(task.progress) || 0))}%"></div></div><div class="task-assignees"><strong>Responsible employees</strong>${assigned.length ? `<ul>${assigned.map(person => `<li>${h(person.name || `User #${person.id}`)} <small>#${Number(person.id)}</small>${person.progress != null ? `<span>${h(person.status)} · ${Number(person.progress)}%</span>` : ''}</li>`).join('')}</ul>` : '<p>Unassigned</p>'}</div>${canManage ? `<div class="project-task-actions"><button type="button" data-edit-task="${Number(task.id)}">Edit task</button><button type="button" class="danger-action" data-delete-task="${Number(task.id)}">Delete</button></div>` : canUpdateOwn ? `<form class="employee-task-update" data-progress-form="${Number(task.id)}"><label>My progress<input name="progress" type="number" min="0" max="100" value="${Number(ownAssignment.progress) || 0}"></label><label>My status<select name="status">${['PENDING','IN_PROGRESS','COMPLETED'].map(value => `<option ${ownAssignment.status === value ? 'selected' : ''}>${value}</option>`).join('')}</select></label><button type="submit">Update my progress</button><p class="form-feedback" aria-live="polite"></p></form>` : ''}</article>`
    }).join('') : '<p class="empty-state">No tasks match this filter.</p>'

    list.querySelectorAll('[data-edit-task]').forEach(button => button.addEventListener('click', () => {
      const task = tasks.find(row => Number(row.id) === Number(button.dataset.editTask))
      const teamLeadTeams = role === 'TEAM_LEAD' ? assignedTeams.filter(team => Number(team.teamLeadUserId) === Number(user.id)) : []
      const authorizedTeamIds = new Set(teamLeadTeams.map(team => Number(team.id)))
      const projectTeamIds = new Set(assignedTeams.map(team => Number(team.id)))
      const assignable = projectMembers.filter(member => {
        if (privileged) return true
        const allowedTeamIds = isManager ? projectTeamIds : authorizedTeamIds
        return teamMemberRows.some(row => allowedTeamIds.has(Number(row.team.id)) && row.members.some(teamMember => Number(teamMember.userId) === Number(member.userId)))
      })
      const options = assignable.map(member => {
        const person = users.find(row => Number(row.id) === Number(member.userId))
        const existing = (task.assignedUsers || []).some(row => Number(row.id) === Number(member.userId))
        return `<option value="${Number(member.userId)}" ${existing ? 'selected' : ''}>${h(person?.name || `User #${member.userId}`)} (#${Number(member.userId)})</option>`
      }).join('')
      const editor = document.createElement('form')
      editor.className = 'task-editor inline-task-editor'
      editor.innerHTML = `<h5>Edit task and assignees</h5><label>Title<input name="title" required value="${h(task.title)}"></label><label>Description<textarea name="description" rows="3" required>${h(task.description || '')}</textarea></label><div class="task-editor-row"><label>Priority<select name="priority">${['LOW','MEDIUM','HIGH','URGENT'].map(value => `<option ${task.priority === value ? 'selected' : ''}>${value}</option>`).join('')}</select></label><label>Status<select name="status">${['PENDING','IN_PROGRESS','COMPLETED','CLOSED'].map(value => `<option ${task.status === value ? 'selected' : ''}>${value}</option>`).join('')}</select></label><label>Deadline<input name="deadline" type="date" required value="${h(task.deadline || '')}"></label></div><label>Assigned project members<select name="assignedUserIds" multiple>${options}</select></label><div class="task-editor-actions"><button class="primary-action" type="submit">Save changes</button><button type="button" data-cancel-editor>Cancel</button></div><p class="form-feedback" aria-live="polite"></p>`
      editor.addEventListener('submit', async event => {
        event.preventDefault()
        const data = new FormData(editor)
        const button = editor.querySelector('button[type=submit]')
        button.disabled = true
        try {
          await updateProjectTask(task.id, { title: data.get('title'), description: data.get('description'), priority: data.get('priority'), status: data.get('status'), deadline: data.get('deadline'), assignedUserIds: [...editor.elements.assignedUserIds.selectedOptions].map(option => Number(option.value)) })
          await loadTaskData()
        } catch (error) { editor.querySelector('.form-feedback').textContent = error.message; button.disabled = false }
      })
      editor.querySelector('[data-cancel-editor]').addEventListener('click', () => editor.remove())
      button.closest('.project-task-card').append(editor)
    }))
    list.querySelectorAll('[data-delete-task]').forEach(button => button.addEventListener('click', async () => {
      if (!window.confirm('Delete this project task?')) return
      button.disabled = true
      try { await deleteProjectTask(Number(button.dataset.deleteTask)); await loadTaskData() }
      catch (error) { document.querySelector('#tasksError').textContent = error.message; button.disabled = false }
    }))
    list.querySelectorAll('[data-progress-form]').forEach(form => form.addEventListener('submit', async event => {
      event.preventDefault()
      const data = new FormData(form)
      const button = form.querySelector('button'); button.disabled = true
      try { await updateMyTaskProgress(Number(form.dataset.progressForm), Number(data.get('progress')), data.get('status')); await loadTaskData() }
      catch (error) { form.querySelector('.form-feedback').textContent = error.message; button.disabled = false }
    }))
  }

  async function loadTaskData() {
    const list = document.querySelector('#projectTaskList')
    list.innerHTML = '<p>Loading project tasks…</p>'
    const [taskResult, memberResult] = await Promise.allSettled([getProjectTasks(projectId), getProjectMembers(projectId)])
    if (taskResult.status === 'rejected') {
      list.innerHTML = `<p class="project-load-error">${h(taskResult.reason.message || 'Unable to load project tasks.')}</p>`
      document.querySelector('#tasksError').textContent = 'Task information could not be loaded.'
      document.querySelector('#projectCompletion').textContent = '—'
      document.querySelector('#projectCompletionSummary').textContent = 'Task progress unavailable.'
      return
    }
    tasks = taskResult.value
    document.querySelector('#projectCompletion').textContent = `${tasks.length ? Math.round(tasks.reduce((sum, task) => sum + (Number(task.progress) || 0), 0) / tasks.length) : 0}%`
    const completion = Number.parseInt(document.querySelector('#projectCompletion').textContent, 10) || 0
    document.querySelector('#projectCompletionBar').style.width = `${completion}%`
    document.querySelector('#projectCompletionSummary').textContent = `${tasks.filter(task => ['COMPLETED', 'CLOSED'].includes(task.status)).length} of ${tasks.length} tasks complete`
    if (memberResult.status === 'fulfilled') projectMembers = memberResult.value
    else {
      projectMembers = []
      membershipLoadError = memberResult.reason
      document.querySelector('#tasksError').textContent = `Project member data unavailable; task updates are disabled. ${memberResult.reason.message}`
    }
    const managerCanManage = privileged || isManager
    let canManage = managerCanManage
    if (isManager) {
      try {
        assignedTeams = await teamsPromise
        teamMemberRows = await loadProjectTeamMemberRows()
      } catch (error) {
        teamLoadError = error
        document.querySelector('#tasksError').textContent = `Task assignment options are unavailable because project teams could not be loaded: ${error.message}`
      }
    }
    if (role === 'TEAM_LEAD' && !managerCanManage) {
      try {
        assignedTeams = await teamsPromise
        canManage = assignedTeams.some(team => Number(team.teamLeadUserId) === Number(user.id))
        if (canManage) {
          const ledTeams = assignedTeams.filter(team => Number(team.teamLeadUserId) === Number(user.id))
          teamMemberRows = await Promise.all(ledTeams.map(async team => ({ team, members: await getTeamMembers(team.id) })))
        }
      } catch (error) {
        canManage = false
        document.querySelector('#tasksError').textContent = `Tasks are visible, but team lead permissions could not be checked: ${error.message}`
      }
    }
    const canAssignMember = member => {
      if (privileged) return true
      if (isManager || role === 'TEAM_LEAD') {
        return teamMemberRows.some(row => row.members.some(teamMember => Number(teamMember.userId) === Number(member.userId)))
      }
      return false
    }
    const assignableProjectMembers = projectMembers.filter(canAssignMember)
    const canCreate = canManage && !membershipLoadError && !teamLoadError
    const action = document.querySelector('#taskCreateAction')
    const container = document.querySelector('#createTaskContainer')
    action.innerHTML = canCreate ? '<button id="newTaskButton" class="primary-action" type="button">Create task</button>' : ''
    if (canCreate) {
      container.innerHTML = `<form id="createTaskForm" class="task-editor" hidden><h4>Create a project task</h4><label>Title<input name="title" required maxlength="200"></label><label>Description<textarea name="description" required rows="3"></textarea></label><div class="task-editor-row"><label>Priority<select name="priority"><option>LOW</option><option selected>MEDIUM</option><option>HIGH</option><option>URGENT</option></select></label><label>Deadline<input name="deadline" type="date" required></label></div>${isManager ? '<div class="recommendation-tools"><label>Required skills (comma separated)<input id="requiredSkills" placeholder="Java, SQL, testing"></label><button id="recommendEmployees" type="button">Suggest project members</button><small>Rule-based matching uses skills, experience, and current workload.</small><p id="recommendationFeedback" class="ai-result" aria-live="polite"></p></div>' : ''}<label>Assigned project members<select name="assignedUserIds" multiple>${assignableProjectMembers.map(member => { const person = users.find(row => Number(row.id) === Number(member.userId)); return `<option value="${Number(member.userId)}">${h(person?.name || `User #${member.userId}`)} (#${Number(member.userId)})</option>` }).join('')}</select><small>Use Ctrl or Command to choose multiple employees.</small></label><div class="task-editor-actions"><button class="primary-action" type="submit">Create task</button><button type="button" id="cancelCreateTask">Cancel</button></div><p class="form-feedback" id="createTaskFeedback" aria-live="polite"></p></form>`
      document.querySelector('#newTaskButton').addEventListener('click', () => { const form = document.querySelector('#createTaskForm'); form.hidden = !form.hidden })
      document.querySelector('#cancelCreateTask').addEventListener('click', () => { const form = document.querySelector('#createTaskForm'); form.reset(); form.hidden = true })
      if (isManager) document.querySelector('#recommendEmployees').addEventListener('click', async event => {
        const button = event.currentTarget
        const feedback = document.querySelector('#recommendationFeedback')
        const skills = document.querySelector('#requiredSkills').value.split(',').map(skill => skill.trim()).filter(Boolean)
        if (!skills.length) { feedback.textContent = 'Enter at least one skill.'; return }
        button.disabled = true
        feedback.textContent = 'Finding matching project members…'
        try {
          const result = await getRuleBasedEmployeeRecommendations(skills)
          const projectMemberIds = new Set(assignableProjectMembers.map(member => Number(member.userId)))
          const suggestions = (result.recommendations || []).filter(row => projectMemberIds.has(Number(row.user_id)))
          const select = document.querySelector('#createTaskForm select[name="assignedUserIds"]')
          const suggestedIds = new Set(suggestions.map(row => Number(row.user_id)))
          for (const option of select.options) option.selected = suggestedIds.has(Number(option.value))
          feedback.textContent = suggestions.length ? `Selected ${suggestions.length} matching project member${suggestions.length === 1 ? '' : 's'} using the rule-based ranking.` : 'No matching project members were found. The recommendation service may return employees outside this project, who cannot be assigned here.'
        } catch (error) { feedback.textContent = error.message }
        finally { button.disabled = false }
      })
      document.querySelector('#createTaskForm').addEventListener('submit', async event => {
        event.preventDefault()
        const form = event.currentTarget
        const data = new FormData(form)
        const button = form.querySelector('button[type=submit]'); button.disabled = true
        try {
          await createProjectTask(projectId, { title: data.get('title'), description: data.get('description'), priority: data.get('priority'), deadline: data.get('deadline'), assignedUserIds: [...form.elements.assignedUserIds.selectedOptions].map(option => Number(option.value)) })
          await loadTaskData()
        } catch (error) { document.querySelector('#createTaskFeedback').textContent = error.message; button.disabled = false }
      })
    }
    document.querySelector('#tasksError').textContent = ''
    renderTasks()
  }

  document.querySelector('#taskStatusFilter').addEventListener('change', event => { activeStatus = event.target.value; renderTasks() })
  document.querySelector('#taskSort').addEventListener('change', renderTasks)

  void (async () => {
    try {
      const usersForManager = await getAllUsers()
      users = usersForManager
      const manager = users.find(item => Number(item.id) === Number(project.managerId))
      if (manager) document.querySelector('#projectManagerName').textContent = manager.name
    } catch (error) {
      document.querySelector('#overviewError').textContent = `Manager name unavailable: ${error.message}`
    }
  })()

  void loadTaskData()
}
