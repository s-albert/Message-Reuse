// @vitest-environment jsdom
import 'fake-indexeddb/auto'
import { cleanup, render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import App from '../src/App'
import { loadMessages, saveMessages } from '../src/storage'

beforeEach(async () => {
  sessionStorage.clear()
  history.replaceState(null, '', '/')
  await new Promise<void>((resolve, reject) => {
    const request = indexedDB.deleteDatabase('message-reuse')
    request.onsuccess = () => resolve()
    request.onerror = () => reject(request.error)
  })
  vi.spyOn(window, 'confirm').mockReturnValue(true)
})

afterEach(() => {
  cleanup()
  vi.restoreAllMocks()
})

describe('message management', () => {
  it('saves edits, supports undo and redo, and restores the list on reload', async () => {
    const user = userEvent.setup()
    const view = render(<App />)
    await user.click(await screen.findByRole('button', { name: 'Add message' }))
    await user.type(screen.getByLabelText('Title (optional)'), 'Greeting')
    await user.type(screen.getByLabelText('Message text'), 'Hello')
    await user.click(screen.getByRole('button', { name: 'Undo' }))
    expect((screen.getByLabelText('Message text') as HTMLTextAreaElement).value).toBe('Hell')
    await user.click(screen.getByRole('button', { name: 'Redo' }))
    await user.click(screen.getByRole('button', { name: 'Save' }))
    await screen.findByText('Message saved.')
    await user.click(screen.getByRole('button', { name: 'Back' }))
    expect(await screen.findByText('Greeting')).toBeTruthy()
    view.unmount()
    render(<App />)
    expect(await screen.findByText('Greeting')).toBeTruthy()
    expect(screen.getByText('Hello')).toBeTruthy()
  })

  it('restores an unsaved draft after a reload', async () => {
    const user = userEvent.setup()
    const view = render(<App />)
    await user.click(await screen.findByRole('button', { name: 'Add message' }))
    await user.type(screen.getByLabelText('Message text'), 'Draft')
    await waitFor(() => expect(sessionStorage.getItem('message-reuse-draft')).toContain('Draft'))
    view.unmount()
    render(<App />)
    await waitFor(() => expect((screen.getByLabelText('Message text') as HTMLTextAreaElement).value).toBe('Draft'))
  })

  it('reorders and persists the new order', async () => {
    const user = userEvent.setup()
    render(<App />)
    await user.click(await screen.findByRole('button', { name: 'Reorder' }))
    await user.click(screen.getByRole('button', { name: 'Move Welcome down' }))
    await waitFor(async () => expect((await loadMessages()).messages[0].title).toBe('Sample'))
  })

  it('validates imports before replacing existing messages', async () => {
    const user = userEvent.setup()
    const view = render(<App />)
    await screen.findByRole('button', { name: 'Add message' })
    const input = view.container.querySelector('input[type="file"]') as HTMLInputElement
    const invalid = new File(['[{"title":"broken"}]'], 'invalid.json', { type: 'application/json' })
    Object.defineProperty(invalid, 'text', { value: async () => '[{"title":"broken"}]' })
    await user.upload(input, invalid)
    expect((await screen.findByRole('alert')).textContent).toContain('Existing messages were not changed')
    expect((await loadMessages()).messages[0].title).toBe('Welcome')

    const valid = new File(['[]'], 'empty.json', { type: 'application/json' })
    Object.defineProperty(valid, 'text', { value: async () => '[]' })
    await user.upload(input, valid)
    expect(await screen.findByText('Messages imported.')).toBeTruthy()
    expect((await loadMessages()).messages).toEqual([])
  })

  it('preserves a draft on a concurrent write and can save it as new', async () => {
    const user = userEvent.setup()
    render(<App />)
    await user.click(await screen.findByRole('button', { name: 'Add message' }))
    await user.type(screen.getByLabelText('Message text'), 'My draft')
    const current = await loadMessages()
    await saveMessages([...current.messages, { title: 'Other tab', text: 'Kept' }], current.revision)
    await user.click(screen.getByRole('button', { name: 'Save' }))
    expect((await screen.findByRole('alert')).textContent).toContain('another tab')
    expect((screen.getByLabelText('Message text') as HTMLTextAreaElement).value).toBe('My draft')
    await user.click(screen.getByRole('button', { name: 'Save as new' }))
    await user.click(screen.getByRole('button', { name: 'Save' }))
    await screen.findByText('Message saved.')
    expect((await loadMessages()).messages.slice(-2)).toEqual([
      { title: 'Other tab', text: 'Kept' }, { title: '', text: 'My draft' },
    ])
  })
})
