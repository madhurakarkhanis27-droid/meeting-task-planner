const AI_API_BASE_URL = (import.meta.env.VITE_AI_API_BASE_URL || 'http://localhost:8001').replace(/\/$/, '')

async function request(path, options = {}) {
  const response = await fetch(`${AI_API_BASE_URL}${path}`, {
    ...options,
    headers: { ...(options.body ? { 'Content-Type': 'application/json' } : {}), ...options.headers }
  })
  const result = await response.json().catch(() => ({}))
  if (!response.ok) {
    throw new Error(result.detail || result.message || `AI service request failed (${response.status}).`)
  }
  return result
}

export async function getEmployeeWorkload() {
  const result = await request('/api/workload/employees')
  if (!Array.isArray(result.data)) throw new Error('The workload response had an unexpected format.')
  return result.data
}

export async function getAiServiceHealth() {
  return request('/health')
}

export async function getWorkloadRisk() {
  const result = await request('/api/workload/risk')
  if (!Array.isArray(result.data)) throw new Error('The workload risk response had an unexpected format.')
  return result.data
}

export async function predictProjectRisk(features) {
  return request('/api/project-risk/predict', { method: 'POST', body: JSON.stringify(features) })
}

export async function predictDeadline(features) {
  return request('/api/deadline/predict', { method: 'POST', body: JSON.stringify(features) })
}

// This endpoint ranks employees using explicit skill, experience and workload rules.
export async function getRuleBasedEmployeeRecommendations(requiredSkills) {
  return request('/api/employee-recommendation/recommend', {
    method: 'POST', body: JSON.stringify({ required_skills: requiredSkills })
  })
}
