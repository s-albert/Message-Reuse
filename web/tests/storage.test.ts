import 'fake-indexeddb/auto'
import { beforeEach, describe, expect, it } from 'vitest'
import { loadMessages, saveMessages } from '../src/storage'

beforeEach(async () => {
  await new Promise<void>((resolve, reject) => {
    const request = indexedDB.deleteDatabase('message-reuse')
    request.onsuccess = () => resolve()
    request.onerror = () => reject(request.error)
  })
})

describe('message storage', () => {
  it('persists an explicitly empty list rather than restoring defaults', async () => {
    const initial = await loadMessages()
    expect(initial.messages.length).toBeGreaterThan(0)
    await saveMessages([], initial.revision)
    expect((await loadMessages()).messages).toEqual([])
  })

  it('rejects stale writes rather than overwriting another tab', async () => {
    const snapshot = await loadMessages()
    const results = await Promise.allSettled([
      saveMessages([{ title: 'First', text: 'one' }], snapshot.revision),
      saveMessages([{ title: 'Second', text: 'two' }], snapshot.revision),
    ])
    expect(results.filter((result) => result.status === 'fulfilled')).toHaveLength(1)
    expect(results.filter((result) => result.status === 'rejected')).toHaveLength(1)
    expect((await loadMessages()).messages).toHaveLength(1)
  })

  it('does not replace unreadable stored data', async () => {
    await loadMessages()
    const db = await new Promise<IDBDatabase>((resolve, reject) => {
      const request = indexedDB.open('message-reuse', 1)
      request.onsuccess = () => resolve(request.result)
      request.onerror = () => reject(request.error)
    })
    await new Promise<void>((resolve, reject) => {
      const transaction = db.transaction('data', 'readwrite')
      transaction.objectStore('data').put({ revision: 1, messages: [{ title: 'bad' }] }, 'messages')
      transaction.oncomplete = () => resolve()
      transaction.onabort = () => reject(transaction.error)
    })
    db.close()
    await expect(loadMessages()).rejects.toThrow()
    await expect(saveMessages([], 1)).rejects.toThrow()
    await expect(loadMessages()).rejects.toThrow()
  })
})
