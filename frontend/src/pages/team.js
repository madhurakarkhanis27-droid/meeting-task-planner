
import {
  getAllTeams,
  getTeamMembers,
  getUserTeams,
  getAllUsers,
  getTeamProjects,
  getProjectTeams
} from '../services/teamService.js'
import { getProjects } from '../services/projectService.js'
import { escapeHtml } from '../utils/html.js'

export async function renderTeams(user, onBack) {
  const userName = escapeHtml(user.name || 'User')
  const userRole = escapeHtml(user.role || 'USER')
  document.querySelector('#app').innerHTML = `
    <main class="dashboard-container">
      <div class="dashboard-main">
        <header class="dashboard-header">
          <h1>Team Management</h1>
          <div>
            <span>Welcome, ${userName}</span>
            <button id="backButton">Back to Dashboard</button>
          </div>
        </header>

        <section class="dashboard-content">
          <div class="dashboard-welcome">
            <div>
              <h2>Company Teams</h2>
              <p>Explore teams, team leads and assigned employees.</p>
            </div>
            <span class="role-badge">${userRole}</span>
          </div>

          <div class="team-tabs">
            <button class="team-tab active" data-tab="all">
              All Teams
            </button>
            <button class="team-tab" data-tab="mine">
              My Teams
            </button>
          </div>

          <div id="teamsList">Loading teams...</div>
        </section>
      </div>
    </main>
  `

  document.querySelector('#backButton').addEventListener('click', onBack)

  const teamsList = document.querySelector('#teamsList')
  const tabs = document.querySelectorAll('.team-tab')

  let allTeams = []
  let allUsers = []
  let myTeamIds = []
  let companyProjectsPromise

  const userMap = new Map(
    allUsers.map(item => [Number(item.id), item])
  )

  function getUserName(userId) {
    const employee = userMap.get(Number(userId))
    return employee ? employee.name : `User #${userId}`
  }

  async function displayTeams(type) {
    tabs.forEach(tab => {
      tab.classList.toggle('active', tab.dataset.tab === type)
    })

    const teams = type === 'mine'
      ? allTeams.filter(team => myTeamIds.includes(Number(team.id)))
      : allTeams

    if (teams.length === 0) {
      teamsList.innerHTML = `
        <div class="team-empty">
          ${type === 'mine'
            ? 'You are not a member of any team yet.'
            : 'No teams found.'}
        </div>
      `
      return
    }

    teamsList.innerHTML = '<p>Loading team details...</p>'

    const teamCards = await Promise.all(
      teams.map(async team => {
        try {
          const members = await getTeamMembers(team.id)

          const leadName = getUserName(team.teamLeadUserId)

          const memberCards = members.length
            ? members.map(member => {
                const employee = userMap.get(Number(member.userId))

                return `
                  <div class="team-member">
                    <div class="member-avatar">
                      ${escapeHtml((employee?.name || 'U').charAt(0).toUpperCase())}
                    </div>
                    <div class="member-details">
                      <strong>${escapeHtml(employee?.name || `User #${member.userId}`)}</strong>
                      <span>${escapeHtml(employee?.department || 'Department not specified')}</span>
                    </div>
                  </div>
                `
              }).join('')
            : '<p class="team-no-members">No members assigned.</p>'

          let projectMarkup = ''

          try {
            const assignments = await getTeamProjects(team.id)
            const companyProjects = assignments.length
              ? await (companyProjectsPromise ||= getProjects())
              : []
            const projectsById = new Map(
              companyProjects.map(project => [Number(project.id), project])
            )
            const projects = assignments
              .map(assignment => projectsById.get(Number(assignment.projectId)))
              .filter(Boolean)

            const failedProjectCount = assignments.length - projects.length

            projectMarkup = projects.length
              ? `
                  <div class="team-project-list">
                    ${projects.map(project => `
                      <article class="team-project">
                        <div>
                          <strong>${escapeHtml(project.name || 'Untitled project')}</strong>
                          <span>${escapeHtml(project.status || 'Status not specified')}</span>
                        </div>
                        <small>
                          Priority: ${escapeHtml(project.priority || 'Not specified')}
                          <span aria-hidden="true"> · </span>
                          Deadline: ${escapeHtml(project.endDate || 'Not specified')}
                        </small>
                      </article>
                    `).join('')}
                  </div>
                  ${failedProjectCount
                    ? `<p class="team-projects-note">
                        ${failedProjectCount} assigned project(s) could not be loaded.
                      </p>`
                    : ''}
                `
              : `
                  <p class="team-no-members">
                    ${failedProjectCount
                      ? 'Unable to load project details for this team.'
                      : 'No projects assigned.'}
                  </p>
                `
          } catch (error) {
            console.warn(`Unable to load projects for team ${team.id}:`, error)
            projectMarkup = `
              <p class="team-error">
                Unable to load projects assigned to this team.
              </p>
            `
          }

          return `
            <article class="team-card">
              <div class="team-card-header">
                <div>
                  <h3>${escapeHtml(team.name)}</h3>
                  <p>${escapeHtml(team.description || 'No description available.')}</p>
                </div>
                <span class="team-member-count">
                  ${members.length} Members
                </span>
              </div>

              <div class="team-lead">
                <span class="team-detail-label">Team Lead</span>
                <strong>${escapeHtml(leadName)}</strong>
              </div>

              <div class="team-members-section">
                <h4>Team Members</h4>
                <div class="team-members-list">
                  ${memberCards}
                </div>
              </div>

              <div class="team-projects-section">
                <h4>Assigned Projects</h4>
                ${projectMarkup}
              </div>
            </article>
          `
        } catch (error) {
          console.warn(`Unable to load team ${team.id}:`, error)

          return `
            <article class="team-card">
              <h3>${escapeHtml(team.name)}</h3>
              <p>${escapeHtml(team.description || '')}</p>
              <p class="team-error">Unable to load team members.</p>
            </article>
          `
        }
      })
    )

    teamsList.innerHTML = teamCards.join('')
  }

  try {
    const isProjectManager = String(user.role || '').replace(/^ROLE_/, '').toUpperCase() === 'PROJECT_MANAGER'
    const [teams, users, myTeams] = await Promise.all([
      getAllTeams(),
      getAllUsers(),
      isProjectManager ? Promise.resolve([]) : getUserTeams(user.id)
    ])

    allTeams = teams
    allUsers = users

    allTeams = [...teams].sort((a, b) =>
      a.name.localeCompare(b.name)
    )

    // Create the user lookup after fetching users.
    userMap.clear()
    allUsers.forEach(item => {
      userMap.set(Number(item.id), item)
    })

    if (isProjectManager) {
      companyProjectsPromise ||= getProjects()
      const projects = await companyProjectsPromise
      const managedProjectIds = projects
        .filter(project => Number(project.managerId) === Number(user.id))
        .map(project => project.id)
      const projectTeamRows = await Promise.all(
        managedProjectIds.map(projectId => getProjectTeams(projectId))
      )
      myTeamIds = projectTeamRows
        .flat()
        .map(assignment => Number(assignment.teamId))
    } else {
      myTeamIds = myTeams.map(item => Number(item.teamId))
      allTeams
        .filter(team => Number(team.teamLeadUserId) === Number(user.id))
        .forEach(team => myTeamIds.push(Number(team.id)))
    }
    myTeamIds = [...new Set(myTeamIds)]

    await displayTeams('all')

  } catch (error) {
    console.warn('Error loading teams:', error)
    teamsList.innerHTML = '<p class="team-error"></p>'
    teamsList.querySelector('.team-error').textContent =
      error.message || 'Unable to load teams. Please try again.'
  }

  tabs.forEach(tab => {
    tab.addEventListener('click', () => {
      displayTeams(tab.dataset.tab)
    })
  })
}
