let sessionExpiredEventDispatched = false

export function resetSessionExpiredState() {
  sessionExpiredEventDispatched = false
}

export async function throwApiError(response, fallbackMessage) {
  if (response.status === 401) {
    if (!sessionExpiredEventDispatched) {
      sessionExpiredEventDispatched = true
      window.dispatchEvent(new CustomEvent('app:session-expired'))
    }
    throw new Error('Your session has expired. Please sign in again.')
  }

  if (response.status === 403) {
    let serverMessage = ''
    try {
      const result = await response.json()
      serverMessage = result.message || ''
    } catch {
      // Some security responses have no JSON body.
    }

    throw new Error(serverMessage || 'You do not have permission to view this information.')
  }

  let serverMessage = ''
  try {
    const result = await response.json()
    serverMessage = result.message || ''
  } catch {
    // Use the fallback for empty or non-JSON error responses.
  }

  throw new Error(serverMessage || fallbackMessage)
}

export async function readJson(response, fallbackMessage) {
  try {
    return await response.json()
  } catch {
    throw new Error(fallbackMessage)
  }
}
