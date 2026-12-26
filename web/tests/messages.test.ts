import { describe, expect, it } from 'vitest'
import { formatMessage, mapsLink, parseMessages } from '../src/messages'

describe('message backups and formatting', () => {
  it('preserves order, unicode, multiline text, and missing titles', () => {
    expect(parseMessages('[{"title":"Grüße","text":"Hello\\n#TIME"},{"text":"https://example.com"}]'))
      .toEqual([{ title: 'Grüße', text: 'Hello\n#TIME' }, { title: '', text: 'https://example.com' }])
    expect(parseMessages('[]')).toEqual([])
  })

  it('rejects invalid backups instead of accepting partial data', () => {
    expect(() => parseMessages('[{"text":"ok"},{"title":"missing text"}]')).toThrow()
    expect(() => parseMessages('{"text":"not a list"}')).toThrow()
    expect(() => parseMessages('[{"text":3}]')).toThrow()
  })

  it('expands every placeholder without mutating the template', () => {
    const now = new Date('2024-01-02T03:04:00Z')
    const template = '#DATE #TIME #DATE #TIME #GEO #GEO'
    const date = new Intl.DateTimeFormat('en-GB', { dateStyle: 'medium' }).format(now)
    const time = new Intl.DateTimeFormat('en-GB', { timeStyle: 'short' }).format(now)
    const link = mapsLink(-33.86, 151.2)
    expect(formatMessage(template, now, 'en-GB', link)).toBe(`${date} ${time} ${date} ${time} ${link} ${link}`)
    expect(template).toBe('#DATE #TIME #DATE #TIME #GEO #GEO')
    expect(link).toBe('https://www.google.com/maps/search/?api=1&query=-33.86%2C151.2')
  })
})
