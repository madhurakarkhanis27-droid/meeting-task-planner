import { throwApiError, readJson } from './apiErrors.js'

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api'

export async function getWorkloadSummary() {
  const response = await fetch(`${API_BASE_URL}/workload`, {
    method: 'GET',
    credentials: 'include'
  })

  if (!response.ok) await throwApiError(response, 'Unable to load employee workload summary.')

  const result = await readJson(response, 'The employee workload summary was empty or invalid.')
  if (!Array.isArray(result)) throw new Error('The employee workload summary had an unexpected format.')
  return result
}

export async function getSpringWorkloadInsights() {
  const summaries = await getWorkloadSummary()
  return summaries.map(row => {
    const pending = Number(row.pendingTasks) || 0
    const inProgress = Number(row.inProgressTasks) || 0
    const overdue = Number(row.overdueTasks) || 0
    const active = pending + inProgress
    let riskScore = 0
    if (active >= 5) riskScore += 40
    else if (active >= 3) riskScore += 25
    else if (active >= 1) riskScore += 10
    if (pending >= 3) riskScore += 25
    else if (pending >= 1) riskScore += 10
    if (overdue >= 3) riskScore += 35
    else if (overdue >= 1) riskScore += 20
    riskScore = Math.min(riskScore, 100)

    return {
      user_id: row.id,
      employee_name: row.name,
      active_work: active,
      pending_assignments: pending,
      in_progress_assignments: inProgress,
      overdue_assignments: overdue,
      workload_level: active === 0 ? 'NO_ACTIVE_WORK' : active <= 2 ? 'LIGHT' : active <= 4 ? 'MODERATE' : 'HIGH',
      risk_score: riskScore,
      risk_level: riskScore >= 70 ? 'HIGH' : riskScore >= 35 ? 'MEDIUM' : 'LOW'
    }
  })
}
