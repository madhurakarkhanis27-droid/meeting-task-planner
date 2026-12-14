
import { throwApiError, readJson } from './apiErrors.js'

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api'

async function readMeetingPage(response, fallbackMessage) {
  if (!response.ok) await throwApiError(response, fallbackMessage)
  const result = await readJson(response, 'The meetings response was empty or invalid.')
  if (!result.success || !Array.isArray(result.data?.content)) {
    throw new Error(result.message || 'The meetings response had an unexpected format.')
  }
  return result.data
}

// Fetch all company meetings
export async function getAllMeetings() {
  const response = await fetch(
    `${API_BASE_URL}/meetings?page=0&size=100`,
    {
      method: 'GET',
      credentials: 'include'
    }
  )

  return readMeetingPage(response, 'Unable to fetch meetings.')
}

// Fetch meetings assigned to the logged-in employee
export async function getMyMeetings(userId) {
  const response = await fetch(
    `${API_BASE_URL}/meetings/attendee/${userId}?page=0&size=100`,
    {
      method: 'GET',
      credentials: 'include'
    }
  )

  return readMeetingPage(response, 'Unable to fetch your meetings.')
}

// Fetch meeting participants
export async function getMeetingEmployees(meetingId) {
  const response = await fetch(
    `${API_BASE_URL}/meetings/${meetingId}/employees`,
    {
      method: 'GET',
      credentials: 'include'
    }
  )

  if (!response.ok) {
    await throwApiError(response, 'Unable to fetch meeting participants.')
  }

  const employees = await readJson(response, 'The meeting participants response was empty or invalid.')
  if (!Array.isArray(employees)) {
    throw new Error('The meeting participants response had an unexpected format.')
  }
  return employees
}
