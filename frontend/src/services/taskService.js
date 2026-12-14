
import { throwApiError, readJson } from './apiErrors.js'
import { getCurrentSession } from './authService.js'

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api'

function csrfHeaders(json = false) {
  const token = document.cookie.split('; ').find(cookie => cookie.startsWith('XSRF-TOKEN='))
  const headers = {}
  if (json) headers['Content-Type'] = 'application/json'
  if (token) headers['X-XSRF-TOKEN'] = decodeURIComponent(token.slice('XSRF-TOKEN='.length))
  return headers
}

async function sendTaskRequest(url, options, fallback) {
  const send = (refreshCsrf = false) => {
    const refreshedHeaders = { ...options.headers }
    delete refreshedHeaders['X-XSRF-TOKEN']
    const requestOptions = refreshCsrf
      ? {
          ...options,
          headers: {
            ...refreshedHeaders,
            ...csrfHeaders(Boolean(options.headers?.['Content-Type']))
          }
        }
      : options
    return fetch(url, { credentials: 'include', ...requestOptions })
  }
  let response = await send()

  if (response.status === 401) {
    const session = await getCurrentSession().catch(() => null)
    if (session?.user) {
      response = await send(true)
    }
  }

  if (!response.ok) await throwApiError(response, fallback)
  if (response.status === 204) return null
  return readJson(response, 'The task response was empty or invalid.')
}

export async function getProjectTasks(projectId) {
  const response = await fetch(`${API_BASE_URL}/tasks/project/${projectId}`, { credentials: 'include' })
  if (!response.ok) await throwApiError(response, 'Unable to fetch project tasks.')
  const result = await readJson(response, 'The project tasks response was empty or invalid.')
  if (!result.success || !Array.isArray(result.data)) throw new Error(result.message || 'The project tasks response had an unexpected format.')
  return result.data
}

export async function createProjectTask(projectId, task) {
  return sendTaskRequest(`${API_BASE_URL}/tasks/project/${projectId}`, {
    method: 'POST', headers: csrfHeaders(true), body: JSON.stringify(task)
  }, 'Unable to create the task.')
}

export async function updateProjectTask(taskId, task) {
  return sendTaskRequest(`${API_BASE_URL}/tasks/${taskId}`, {
    method: 'PUT', headers: csrfHeaders(true), body: JSON.stringify(task)
  }, 'Unable to update the task.')
}

export async function deleteProjectTask(taskId) {
  return sendTaskRequest(`${API_BASE_URL}/tasks/${taskId}`, {
    method: 'DELETE', headers: csrfHeaders()
  }, 'Unable to delete the task.')
}

export async function updateMyTaskProgress(taskId, progress, status) {
  return sendTaskRequest(`${API_BASE_URL}/tasks/${taskId}/progress`, {
    method: 'PATCH', headers: csrfHeaders(true), body: JSON.stringify({ progress, status })
  }, 'Unable to update task progress.')
}

export async function getMyTasks(userId) {
  const allTasks = []

  // Fetch the first page
  const firstResponse = await fetch(
    `${API_BASE_URL}/tasks/user/${userId}`,
    {
      method: 'GET',
      credentials: 'include'
    }
  )

  if (!firstResponse.ok) {
    await throwApiError(firstResponse, 'Unable to fetch your tasks.')
  }

  const firstResult = await readJson(firstResponse, 'The tasks response was empty or invalid.')

  if (!firstResult.success) {
    throw new Error(firstResult.message || 'Unable to fetch tasks.')
  }

  const firstPage = firstResult.data
  if (!Array.isArray(firstPage?.content)) {
    throw new Error('The tasks response had an unexpected format.')
  }

  allTasks.push(...firstPage.content)

  // Fetch remaining pages, if any
  for (let page = 1; page < firstPage.totalPages; page++) {
    const response = await fetch(
      `${API_BASE_URL}/tasks/user/${userId}?page=${page}&size=${firstPage.size}`,
      {
        method: 'GET',
        credentials: 'include'
      }
    )

    if (!response.ok) {
      await throwApiError(response, 'Unable to fetch all your tasks.')
    }

    const result = await readJson(response, 'A tasks page response was empty or invalid.')

    if (!result.success) {
      throw new Error(result.message || 'Unable to fetch tasks.')
    }

    if (!Array.isArray(result.data?.content)) {
      throw new Error('A tasks page response had an unexpected format.')
    }
    allTasks.push(...result.data.content)
  }

  return {
    ...firstPage,
    content: allTasks,
    totalElements: allTasks.length,
    totalPages: 1
  }
}
