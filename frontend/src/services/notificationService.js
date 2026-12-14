import { throwApiError, readJson } from './apiErrors.js'

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api'

async function readApiResponse(response, fallbackMessage) {
  if (!response.ok) await throwApiError(response, fallbackMessage)
  const result = await readJson(response, 'The notifications response was empty or invalid.')
  if (result.success === false) throw new Error(result.message || fallbackMessage)

  return result
}

export async function getNotifications(page = 0, size = 20) {
  const response = await fetch(
    `${API_BASE_URL}/notifications?page=${page}&size=${size}`,
    { method: 'GET', credentials: 'include' }
  )

  const result = await readApiResponse(response, 'Unable to load notifications.')
  if (!result.data || !Array.isArray(result.data.content)) {
    throw new Error('The notifications response had an unexpected format.')
  }
  return result.data
}

export async function getUnreadNotificationCount() {
  const response = await fetch(`${API_BASE_URL}/notifications/unread-count`, {
    method: 'GET',
    credentials: 'include'
  })

  if (!response.ok) await throwApiError(response, 'Unable to load unread notification count.')

  const count = Number(await readJson(response, 'The unread notification count was empty or invalid.'))
  if (!Number.isFinite(count)) throw new Error('The unread notification count was invalid.')
  return count
}

function getCsrfCookie() {
  const cookie = document.cookie
    .split('; ')
    .find(item => item.startsWith('XSRF-TOKEN='))

  return cookie ? decodeURIComponent(cookie.slice('XSRF-TOKEN='.length)) : ''
}

async function notificationWriteRequest(path) {
  // A safe request lets Spring Security issue its CSRF cookie if needed.
  let csrfToken = getCsrfCookie()
  if (!csrfToken) {
    await getUnreadNotificationCount()
    csrfToken = getCsrfCookie()
  }

  const headers = csrfToken ? { 'X-XSRF-TOKEN': csrfToken } : {}
  const response = await fetch(`${API_BASE_URL}${path}`, {
    method: 'PATCH',
    credentials: 'include',
    headers
  })

  if (!response.ok) await throwApiError(response, 'Unable to update notification status.')
}

export async function markNotificationAsRead(notificationId) {
  await notificationWriteRequest(`/notifications/${notificationId}/read`)
}

export async function markAllNotificationsAsRead() {
  await notificationWriteRequest('/notifications/read-all')
}
