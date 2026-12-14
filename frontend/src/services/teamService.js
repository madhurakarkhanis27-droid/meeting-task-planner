
import { throwApiError, readJson } from './apiErrors.js'

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api'

async function readList(response, message) {
  const result = await readJson(response, message)
  if (!Array.isArray(result)) {
    throw new Error('The server returned an unexpected list format.')
  }
  return result
}

// Fetch all company teams
export async function getAllTeams() {
  const response = await fetch(`${API_BASE_URL}/teams`, {
    method: 'GET',
    credentials: 'include'
  })

  if (!response.ok) {
    await throwApiError(response, 'Unable to fetch teams.')
  }

  return readList(response, 'The teams response was empty or invalid.')
}

// Fetch one team referenced by a project-team assignment.
export async function getTeamById(teamId) {
  const response = await fetch(`${API_BASE_URL}/teams/${teamId}`, {
    method: 'GET',
    credentials: 'include'
  })
  if (!response.ok) await throwApiError(response, 'Unable to fetch team details.')
  const team = await readJson(response, 'The team response was empty or invalid.')
  if (!team || typeof team !== 'object' || Number(team.id) !== Number(teamId)) {
    throw new Error(`The server returned invalid details for team #${teamId}.`)
  }
  return team
}

// Fetch members belonging to a team
export async function getTeamMembers(teamId) {
  const response = await fetch(
    `${API_BASE_URL}/team-members/team/${teamId}`,
    {
      method: 'GET',
      credentials: 'include'
    }
  )

  if (!response.ok) {
    await throwApiError(response, 'Unable to fetch team members.')
  }

  return readList(response, 'The team members response was empty or invalid.')
}

// Fetch teams belonging to a user
export async function getUserTeams(userId) {
  const response = await fetch(
    `${API_BASE_URL}/team-members/user/${userId}`,
    {
      method: 'GET',
      credentials: 'include'
    }
  )

  if (!response.ok) {
    await throwApiError(response, 'Unable to fetch your teams.')
  }

  return readList(response, 'Your teams response was empty or invalid.')
}

// Fetch project-team mappings for a team. The backend allows any
// authenticated user to read these assignments.
export async function getTeamProjects(teamId) {
  const response = await fetch(
    `${API_BASE_URL}/project-teams/team/${teamId}`,
    {
      method: 'GET',
      credentials: 'include'
    }
  )

  if (!response.ok) {
    await throwApiError(response, 'Unable to fetch projects assigned to this team.')
  }

  return readList(response, 'The team projects response was empty or invalid.')
}

// Fetch every team assignment for one project.
export async function getProjectTeams(projectId) {
  const response = await fetch(
    `${API_BASE_URL}/project-teams/project/${projectId}`,
    { method: 'GET', credentials: 'include' }
  )
  if (!response.ok) await throwApiError(response, 'Unable to fetch teams assigned to this project.')
  return readList(response, 'The project teams response was empty or invalid.')
}

// Fetch all users for displaying team lead and member names
export async function getAllUsers() {
  const pageSize = 100
  const allUsers = []
  let page = 0
  let totalPages = 1

  while (page < totalPages) {
    const response = await fetch(
      `${API_BASE_URL}/users/list?page=${page}&size=${pageSize}`,
      { method: 'GET', credentials: 'include' }
    )

    if (!response.ok) await throwApiError(response, 'Unable to fetch users.')

    const result = await readJson(response, 'The users response was empty or invalid.')
    if (!result.success || !Array.isArray(result.data?.content)) {
      throw new Error(result.message || 'The users response had an unexpected format.')
    }

    allUsers.push(...result.data.content)
    totalPages = Number(result.data.totalPages) || 0
    page += 1
  }

  return allUsers
}
