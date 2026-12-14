import test from 'node:test'
import assert from 'node:assert/strict'
import { extractAssignedTeamIds, mapTeamMembersToPeople, resolveTeamLeadName } from '../src/utils/projectTeamMapping.js'

test('extracts unique team IDs from ProjectTeam response rows', () => {
  assert.deepEqual(extractAssignedTeamIds([
    { id: 1, projectId: 42, teamId: 7 },
    { id: 2, projectId: 42, teamId: '9' },
    { id: 3, projectId: 42, teamId: 7 },
    { id: 4, projectId: 42, teamId: null }
  ]), [7, 9])
})

test('maps TeamMember user IDs to employee names and keeps an ID fallback', () => {
  assert.deepEqual(mapTeamMembersToPeople(
    [{ id: 1, teamId: 7, userId: 15 }, { id: 2, teamId: 7, userId: 16 }],
    [{ id: 15, name: 'Asha Rao' }]
  ), [
    { id: 15, name: 'Asha Rao' },
    { id: 16, name: 'User #16' }
  ])
})

test('resolves a team lead by teamLeadUserId', () => {
  assert.equal(resolveTeamLeadName({ teamLeadUserId: 15 }, [{ id: 15, name: 'Asha Rao' }]), 'Asha Rao')
})
