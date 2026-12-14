
import { throwApiError, readJson } from './apiErrors.js'

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api'

export async function getProjects() {
  const response = await fetch(`${API_BASE_URL}/projects`, {
    method: 'GET',
    credentials: 'include'
  })

  if (!response.ok) {
    await throwApiError(response, 'Unable to fetch projects.')
  }

  return await readJson(response, 'The projects response was empty or invalid.')
}

export async function getMyProjects(userId) {
  const membershipsResponse = await fetch(
    `${API_BASE_URL}/project-members/user/${userId}`,
    {
      method: 'GET',
      credentials: 'include'
    }
  )

  if (!membershipsResponse.ok) {
    await throwApiError(membershipsResponse, 'Unable to fetch your project memberships.')
  }

  const memberships = await readJson(
    membershipsResponse,
    'The project memberships response was empty or invalid.'
  )
  if (!Array.isArray(memberships)) {
    throw new Error('The project memberships response had an unexpected format.')
  }
  const projects = await Promise.all(
    memberships.map(membership => getProjectById(membership.projectId))
  )

  return projects
}

// Fetch project details for a project-team mapping.
export async function getProjectById(projectId) {
  const response = await fetch(`${API_BASE_URL}/projects/${projectId}`, {
    method: 'GET',
    credentials: 'include'
  })

  if (!response.ok) {
    await throwApiError(response, 'Unable to fetch project details.')
  }

  return await readJson(response, 'The project response was empty or invalid.')
}

export async function getProjectMembers(projectId) {
  const response = await fetch(`${API_BASE_URL}/project-members/project/${projectId}`, {
    method: 'GET', credentials: 'include'
  })
  if (!response.ok) await throwApiError(response, 'Unable to fetch project members.')
  const result = await readJson(response, 'The project members response was empty or invalid.')
  if (!Array.isArray(result)) throw new Error('The project members response had an unexpected format.')
  return result
}

