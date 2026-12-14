export function extractAssignedTeamIds(assignments) {
  if (!Array.isArray(assignments)) throw new Error('The project teams response was not a list.')
  return [...new Set(assignments.map(row => Number(row?.teamId)).filter(id => Number.isInteger(id) && id > 0))]
}

export function mapTeamMembersToPeople(members, users) {
  if (!Array.isArray(members)) throw new Error('The team members response was not a list.')
  const userMap = new Map((Array.isArray(users) ? users : []).map(user => [Number(user.id), user]))
  return members.map(member => {
    const id = Number(member?.userId)
    const person = userMap.get(id)
    return { id, name: person?.name || member?.userName || `User #${id}` }
  })
}

export function resolveTeamLeadName(team, users) {
  const id = Number(team?.teamLeadUserId)
  const person = (Array.isArray(users) ? users : []).find(user => Number(user.id) === id)
  return person?.name || team?.teamLeadUserName || (id ? `User #${id}` : 'Not assigned')
}
