import { throwApiError, readJson } from './apiErrors.js'

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api'

async function getBackendData(path, fallback) {
  const response = await fetch(`${API_BASE_URL}${path}`, {
    method: 'GET',
    credentials: 'include'
  })
  if (!response.ok) await throwApiError(response, fallback)
  return readJson(response, fallback)
}

async function getAllEmployees() {
  const employees = []
  let page = 0
  let totalPages = 1

  while (page < totalPages) {
    const result = await getBackendData(
      `/employees?page=${page}&size=100`,
      'Unable to load employees for rule-based recommendations.'
    )
    if (!result.success || !Array.isArray(result.data?.content)) {
      throw new Error(result.message || 'The employee list had an unexpected format.')
    }
    employees.push(...result.data.content)
    totalPages = Number(result.data.totalPages) || 0
    page += 1
  }

  return employees
}

export async function getSpringRuleBasedEmployeeRecommendations(requiredSkills) {
  const required = requiredSkills.map(skill => skill.trim().toLowerCase()).filter(Boolean)
  if (!required.length) throw new Error('Enter at least one required skill.')

  const [employees, skills, workload] = await Promise.all([
    getAllEmployees(),
    getBackendData('/skills', 'Unable to load the skill catalog.'),
    getWorkloadRows()
  ])
  if (!Array.isArray(skills) || !Array.isArray(workload)) {
    throw new Error('Employee skills or workload data had an unexpected format.')
  }

  const skillNames = new Map(skills.map(skill => [Number(skill.id), String(skill.name || '').trim().toLowerCase()]))
  const workloadByEmployee = new Map(workload.map(row => [Number(row.id), row]))
  const employeesWithSkills = await Promise.all(employees.map(async employee => ({
    employee,
    employeeSkills: await getBackendData(
      `/employee-skills/employee/${Number(employee.id)}`,
      `Unable to load skills for ${employee.name || `employee #${employee.id}`}.`
    )
  })))

  const proficiencyValues = { BEGINNER: 1, INTERMEDIATE: 2, ADVANCED: 3 }
  const recommendations = []

  for (const { employee, employeeSkills } of employeesWithSkills) {
    if (!Array.isArray(employeeSkills)) throw new Error('An employee skills response had an unexpected format.')

    const skillMap = new Map(employeeSkills.map(row => [
      skillNames.get(Number(row.skillId)),
      {
        proficiency: String(row.proficiencyLevel || 'BEGINNER').toUpperCase(),
        experience: Number(row.yearsOfExperience) || 0
      }
    ]).filter(([name]) => name))

    const matchedSkills = required.filter(skill => skillMap.has(skill))
    if (!matchedSkills.length) continue
    const missingSkills = required.filter(skill => !skillMap.has(skill))
    const skillMatchScore = matchedSkills.length / required.length * 100
    const proficiencyScore = matchedSkills.reduce((sum, skill) =>
      sum + (proficiencyValues[skillMap.get(skill).proficiency] || 1), 0) / (matchedSkills.length * 3) * 100
    const experienceScore = matchedSkills.reduce((sum, skill) =>
      sum + Math.min(skillMap.get(skill).experience, 5), 0) / (matchedSkills.length * 5) * 100

    const workloadRow = workloadByEmployee.get(Number(employee.id)) || {}
    const activeTasks = Number(workloadRow.activeTasks) || 0
    const overdueTasks = Number(workloadRow.overdueTasks) || 0
    const completedTasks = Number(workloadRow.completedTasks) || 0
    const workloadScore = Math.max(0, 100 - activeTasks * 15 - overdueTasks * 20)
    const recommendationScore = 0.5 * skillMatchScore + 0.2 * proficiencyScore + 0.1 * experienceScore + 0.2 * workloadScore

    recommendations.push({
      user_id: Number(employee.userId),
      employee_name: employee.name,
      matched_skills: matchedSkills,
      missing_skills: missingSkills,
      skill_match_score: Number(skillMatchScore.toFixed(2)),
      proficiency_score: Number(proficiencyScore.toFixed(2)),
      experience_score: Number(experienceScore.toFixed(2)),
      workload_score: Number(workloadScore.toFixed(2)),
      active_tasks: activeTasks,
      overdue_tasks: overdueTasks,
      completed_tasks: completedTasks,
      recommendation_score: Number(recommendationScore.toFixed(2))
    })
  }

  recommendations.sort((left, right) => right.recommendation_score - left.recommendation_score)
  return { recommendations, source: 'spring-rules' }
}

async function getWorkloadRows() {
  const result = await getBackendData('/workload', 'Unable to load workload data for recommendations.')
  if (!Array.isArray(result)) throw new Error('The workload response had an unexpected format.')
  return result
}
