
const API_BASE_URL = 'http://localhost:8081/api'

export async function login(email, password) {
  const response = await fetch(`${API_BASE_URL}/auth/login`, {
    method: 'POST',
    credentials: 'include',
    headers: {
      'Content-Type': 'application/json'
    },
    body: JSON.stringify({
      email,
      password
    })
  })

  const data = await response.json().catch(() => ({}))

  if (!response.ok) {
    throw new Error(
      data.message || 'Login failed. Please check your credentials.'
    )
  }

  return data
}

export async function logout() {
  const response = await fetch(`${API_BASE_URL}/auth/logout`, {
    method: 'POST',
    credentials: 'include'
  })

  if (!response.ok) {
    throw new Error('Logout failed. Please try again.')
  }

  return true
}

export async function getCurrentUser() {
  const response = await fetch(`${API_BASE_URL}/auth/me`, {
    method: 'GET',
    credentials: 'include'
  })

  if (response.ok) {
    return await response.json()
  }

  if (response.status !== 401 && response.status !== 403) {
    throw new Error('Unable to check your sign-in session.')
  }

  // If the short-lived access cookie expired, use the existing refresh cookie.
  const csrfCookie = document.cookie
    .split('; ')
    .find(cookie => cookie.startsWith('XSRF-TOKEN='))
  const csrfToken = csrfCookie
    ? decodeURIComponent(csrfCookie.slice('XSRF-TOKEN='.length))
    : ''

  if (!csrfToken) return null

  const refreshResponse = await fetch(`${API_BASE_URL}/auth/refreshtoken`, {
    method: 'POST',
    credentials: 'include',
    headers: { 'X-XSRF-TOKEN': csrfToken }
  })

  if (refreshResponse.status === 401 || refreshResponse.status === 403) {
    return null
  }
  if (!refreshResponse.ok) {
    throw new Error('Unable to refresh your sign-in session.')
  }

  return await refreshResponse.json()
}
