import { describe, expect, it } from 'vitest'
import { actionLabel, timeAgo } from './format'

describe('actionLabel', () => {
  it('calls moving a resolved ticket back to in progress "Reopen"', () => {
    expect(actionLabel('RESOLVED', 'IN_PROGRESS')).toBe('Reopen')
  })

  it('uses the normal action otherwise', () => {
    expect(actionLabel('OPEN', 'IN_PROGRESS')).toBe('Start work')
    expect(actionLabel('IN_PROGRESS', 'RESOLVED')).toBe('Mark resolved')
  })
})

describe('timeAgo', () => {
  const now = new Date('2027-03-15T12:00:00Z')

  it('formats recent and older times', () => {
    expect(timeAgo('2027-03-15T11:59:30Z', now)).toBe('just now')
    expect(timeAgo('2027-03-15T11:45:00Z', now)).toBe('15 min ago')
    expect(timeAgo('2027-03-15T09:00:00Z', now)).toBe('3 h ago')
    expect(timeAgo('2027-03-14T12:00:00Z', now)).toBe('1 day ago')
    expect(timeAgo('2027-03-10T12:00:00Z', now)).toBe('5 days ago')
  })
})
