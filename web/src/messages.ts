export interface Message {
  title: string
  text: string
}

export const initialMessages: Message[] = [
  {
    title: 'Welcome',
    text: 'Swipe left to edit, right to share. Tap for all actions. Use Reorder to drag messages.',
  },
  { title: 'Sample', text: 'It is #TIME. Sorry, I am late, but will be there in 15 mins...' },
]

export function parseMessages(json: string): Message[] {
  const value: unknown = JSON.parse(json)
  if (!Array.isArray(value)) throw new Error('The backup must contain a list of messages.')
  return value.map((item: unknown, index: number) => {
    if (typeof item !== 'object' || item === null || Array.isArray(item)) {
      throw new Error(`Message ${index + 1} is not an object.`)
    }
    const record = item as Record<string, unknown>
    if (typeof record.text !== 'string' || (record.title !== undefined && typeof record.title !== 'string')) {
      throw new Error(`Message ${index + 1} has an invalid title or text.`)
    }
    return { title: record.title ?? '', text: record.text }
  })
}

export function formatMessage(text: string, now: Date, locale?: string, geoLink?: string): string {
  const date = new Intl.DateTimeFormat(locale, { dateStyle: 'medium' }).format(now)
  const time = new Intl.DateTimeFormat(locale, { timeStyle: 'short' }).format(now)
  const expanded = text.replaceAll('#DATE', date).replaceAll('#TIME', time)
  return geoLink === undefined ? expanded : expanded.replaceAll('#GEO', geoLink)
}

export function mapsLink(latitude: number, longitude: number): string {
  return `https://www.google.com/maps/search/?api=1&query=${latitude}%2C${longitude}`
}

export function downloadMessages(messages: Message[]): void {
  const url = URL.createObjectURL(new Blob([JSON.stringify(messages, null, 2)], { type: 'application/json' }))
  const link = document.createElement('a')
  link.href = url
  link.download = 'message-reuse.json'
  link.click()
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}
