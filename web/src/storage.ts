import { initialMessages, parseMessages } from './messages'
import type { Message } from './messages'

export interface Snapshot {
  messages: Message[]
  revision: number
}

export class StorageConflictError extends Error {
  constructor() {
    super('Messages changed in another tab. Reload the list or save your draft as a new message.')
  }
}

function openDatabase(): Promise<IDBDatabase> {
  return new Promise((resolve, reject) => {
    const request = indexedDB.open('message-reuse', 1)
    let blocked = false
    request.onupgradeneeded = () => request.result.createObjectStore('data')
    request.onerror = () => reject(request.error ?? new Error('Could not open message storage.'))
    request.onblocked = () => {
      blocked = true
      reject(new Error('Message storage is blocked by another tab.'))
    }
    request.onsuccess = () => {
      if (blocked) request.result.close()
      else resolve(request.result)
    }
  })
}

function decodeSnapshot(value: unknown): Snapshot {
  if (value === undefined) return { messages: initialMessages.map((message) => ({ ...message })), revision: 0 }
  if (typeof value !== 'object' || value === null || Array.isArray(value)) throw new Error('Stored messages are unreadable.')
  const record = value as Record<string, unknown>
  if (!Number.isSafeInteger(record.revision) || (record.revision as number) < 1 || !Array.isArray(record.messages)) {
    throw new Error('Stored messages are unreadable.')
  }
  return { messages: parseMessages(JSON.stringify(record.messages)), revision: record.revision as number }
}

export async function loadMessages(): Promise<Snapshot> {
  const db = await openDatabase()
  try {
    return await new Promise((resolve, reject) => {
      const transaction = db.transaction('data', 'readonly')
      const request = transaction.objectStore('data').get('messages')
      let snapshot: Snapshot
      request.onsuccess = () => {
        try {
          snapshot = decodeSnapshot(request.result)
        } catch (error) {
          reject(error)
        }
      }
      transaction.oncomplete = () => resolve(snapshot)
      transaction.onabort = () => reject(transaction.error ?? new Error('Could not read messages.'))
      transaction.onerror = () => reject(transaction.error ?? new Error('Could not read messages.'))
    })
  } finally {
    db.close()
  }
}

export async function saveMessages(messages: Message[], expectedRevision: number): Promise<Snapshot> {
  const db = await openDatabase()
  try {
    return await new Promise((resolve, reject) => {
      const transaction = db.transaction('data', 'readwrite')
      const store = transaction.objectStore('data')
      const request = store.get('messages')
      let failure: unknown
      const next = { messages, revision: expectedRevision + 1 }
      request.onsuccess = () => {
        try {
          if (decodeSnapshot(request.result).revision !== expectedRevision) throw new StorageConflictError()
          store.put(next, 'messages')
        } catch (error) {
          failure = error
          transaction.abort()
        }
      }
      transaction.oncomplete = () => resolve(next)
      transaction.onabort = () => reject(failure ?? transaction.error ?? new Error('Could not save messages.'))
      transaction.onerror = () => reject(transaction.error ?? new Error('Could not save messages.'))
    })
  } finally {
    db.close()
  }
}
