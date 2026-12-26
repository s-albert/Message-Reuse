import { useEffect, useRef, useState } from 'react'
import type { ChangeEvent, TouchEvent } from 'react'
import { downloadMessages, parseMessages } from './messages'
import type { Message } from './messages'
import { Modal } from './Modal'
import { ShareDialog } from './ShareDialog'
import { loadMessages, saveMessages } from './storage'
import type { Snapshot } from './storage'
import './App.css'

interface Editor {
  index: number | null
  original: Message
  draft: Message
  revision: number
  undo: Message[]
  redo: Message[]
}

const draftKey = 'message-reuse-draft'
const emptyMessage = (): Message => ({ title: '', text: '' })
const equal = (a: Message, b: Message) => a.title === b.title && a.text === b.text
const errorText = (error: unknown) => error instanceof Error ? error.message : 'Please try again.'

function readDraft(): Editor | null {
  const json = sessionStorage.getItem(draftKey)
  if (json === null) return null
  const value: unknown = JSON.parse(json)
  if (typeof value !== 'object' || value === null || Array.isArray(value)) throw new Error('The saved draft is unreadable.')
  const record = value as Record<string, unknown>
  if (!(record.index === null || (typeof record.index === 'number' && Number.isSafeInteger(record.index) && record.index >= 0)) ||
      typeof record.revision !== 'number' || !Number.isSafeInteger(record.revision) || record.revision < 0) {
    throw new Error('The saved draft is unreadable.')
  }
  const [original, draft] = parseMessages(JSON.stringify([record.original, record.draft]))
  return { index: record.index, revision: record.revision, original, draft, undo: [], redo: [] }
}

function App() {
  const [snapshot, setSnapshot] = useState<Snapshot | null>(null)
  const [editor, setEditor] = useState<Editor | null>(null)
  const editorRef = useRef<Editor | null>(null)
  const [busy, setBusy] = useState(false)
  const busyRef = useRef(false)
  const [error, setError] = useState('')
  const [draftWarning, setDraftWarning] = useState('')
  const [notice, setNotice] = useState('')
  const [reordering, setReordering] = useState(false)
  const [shareMessage, setShareMessage] = useState<Message | null>(null)
  const [feedback, setFeedback] = useState<string | null>(null)
  const [info, setInfo] = useState(false)
  const touchStart = useRef<{ x: number; y: number } | null>(null)
  const dragIndex = useRef<number | null>(null)
  const fileInput = useRef<HTMLInputElement>(null)
  useEffect(() => { editorRef.current = editor }, [editor])

  useEffect(() => {
    let active = true
    loadMessages().then((loaded) => {
      if (!active) return
      setSnapshot(loaded)
      try {
        const draft = readDraft()
        if (draft) {
          setEditor(draft)
          if (!history.state?.messageReuseEditor) history.pushState({ messageReuseEditor: true }, '')
        }
      } catch {
        setDraftWarning('A saved draft could not be restored. Starting a new edit will replace it.')
      }
    }).catch((failure: unknown) => {
      if (active) setError(`Unable to read saved messages. Your data was left untouched. ${errorText(failure)}`)
    })
    return () => { active = false }
  }, [])

  useEffect(() => {
    if (!editor) return
    let active = true
    try {
      const { index, original, draft, revision } = editor
      sessionStorage.setItem(draftKey, JSON.stringify({ index, original, draft, revision }))
    } catch {
      queueMicrotask(() => {
        if (active) setDraftWarning('The draft could not be saved for reload. Keep this page open until you save it.')
      })
    }
    return () => { active = false }
  }, [editor])

  useEffect(() => {
    const beforeUnload = (event: BeforeUnloadEvent) => {
      const current = editorRef.current
      if (current && !equal(current.draft, current.original)) event.preventDefault()
    }
    const pop = () => {
      const current = editorRef.current
      if (!current) return
      if (busyRef.current || (!equal(current.draft, current.original) && !window.confirm('Discard unsaved changes?'))) {
        history.pushState({ messageReuseEditor: true }, '')
        return
      }
      clearDraft()
      editorRef.current = null
      setEditor(null)
    }
    window.addEventListener('beforeunload', beforeUnload)
    window.addEventListener('popstate', pop)
    return () => {
      window.removeEventListener('beforeunload', beforeUnload)
      window.removeEventListener('popstate', pop)
    }
  }, [])

  function clearDraft() {
    try {
      sessionStorage.removeItem(draftKey)
    } catch {
      setDraftWarning('Could not remove the saved draft from this browser session.')
    }
  }

  async function reload() {
    if (busyRef.current) return
    busyRef.current = true
    setBusy(true)
    setError('')
    try {
      const loaded = await loadMessages()
      setSnapshot(loaded)
      if (!snapshot) {
        try {
          const draft = readDraft()
          if (draft) {
            setEditor(draft)
            if (!history.state?.messageReuseEditor) history.pushState({ messageReuseEditor: true }, '')
          }
        } catch {
          setDraftWarning('A saved draft could not be restored. Starting a new edit will replace it.')
        }
      }
    } catch (failure) {
      setError(`Unable to read saved messages. Your data was left untouched. ${errorText(failure)}`)
    } finally {
      busyRef.current = false
      setBusy(false)
    }
  }

  async function persist(messages: Message[], revision: number): Promise<Snapshot | null> {
    if (busyRef.current) return null
    busyRef.current = true
    setBusy(true)
    setError('')
    setNotice('')
    try {
      const next = await saveMessages(messages, revision)
      setSnapshot(next)
      return next
    } catch (failure) {
      setError(`Unable to save. ${errorText(failure)}`)
      return null
    } finally {
      busyRef.current = false
      setBusy(false)
    }
  }

  function openEditor(index: number | null) {
    if (!snapshot || busyRef.current) return
    const original = index === null ? emptyMessage() : { ...snapshot.messages[index] }
    const next = { index, original, draft: { ...original }, revision: snapshot.revision, undo: [], redo: [] }
    history.pushState({ messageReuseEditor: true }, '')
    editorRef.current = next
    setEditor(next)
    setError('')
    setNotice('')
  }

  function leaveEditor() {
    if (!editor || busy || (!equal(editor.draft, editor.original) && !window.confirm('Discard unsaved changes?'))) return
    clearDraft()
    editorRef.current = null
    setEditor(null)
    setError('')
    if (history.state?.messageReuseEditor) history.back()
  }

  function changeDraft(next: Message) {
    setEditor((current) => current && ({
      ...current, draft: next, undo: [...current.undo, current.draft], redo: [],
    }))
  }

  function undo() {
    setEditor((current) => {
      if (!current || current.undo.length === 0) return current
      const previous = current.undo[current.undo.length - 1]
      return { ...current, draft: previous, undo: current.undo.slice(0, -1), redo: [...current.redo, current.draft] }
    })
  }

  function redo() {
    setEditor((current) => {
      if (!current || current.redo.length === 0) return current
      const next = current.redo[current.redo.length - 1]
      return { ...current, draft: next, undo: [...current.undo, current.draft], redo: current.redo.slice(0, -1) }
    })
  }

  async function saveEditor(event: React.FormEvent) {
    event.preventDefault()
    if (!snapshot || !editor) return
    if (!editor.draft.text.trim()) {
      setError('Message text is required.')
      return
    }
    if (editor.revision !== snapshot.revision) {
      setError('The message list has changed. Save this draft as a new message or discard it.')
      return
    }
    if (editor.index !== null && (!snapshot.messages[editor.index] || !equal(snapshot.messages[editor.index], editor.original))) {
      setError('The original message has changed. Save this draft as a new message or discard it.')
      return
    }
    const messages = [...snapshot.messages]
    const index = editor.index ?? messages.length
    if (editor.index === null) messages.push(editor.draft)
    else messages[index] = editor.draft
    const next = await persist(messages, editor.revision)
    if (next) {
      setEditor({ ...editor, index, original: { ...editor.draft }, revision: next.revision, undo: [], redo: [] })
      setNotice('Message saved.')
    }
  }

  async function saveAsNew() {
    if (!editor || busyRef.current) return
    busyRef.current = true
    setBusy(true)
    try {
      const latest = await loadMessages()
      setSnapshot(latest)
      setEditor({ ...editor, index: null, original: emptyMessage(), revision: latest.revision })
      setError('')
      setNotice('The draft is ready to save as a new message.')
    } catch (failure) {
      setError(`Could not reload messages. ${errorText(failure)}`)
    } finally {
      busyRef.current = false
      setBusy(false)
    }
  }

  async function remove(index: number) {
    if (!snapshot || !window.confirm(`Delete ${snapshot.messages[index].title || 'this message'}?`)) return
    await persist(snapshot.messages.filter((_, position) => position !== index), snapshot.revision)
  }

  async function move(from: number, to: number) {
    if (!snapshot || from === to || to < 0 || to >= snapshot.messages.length) return
    const messages = [...snapshot.messages]
    messages.splice(to, 0, messages.splice(from, 1)[0])
    await persist(messages, snapshot.revision)
  }

  async function importFile(event: ChangeEvent<HTMLInputElement>) {
    const input = event.currentTarget
    const file = input.files?.[0]
    input.value = ''
    if (!file || !snapshot) return
    try {
      const messages = parseMessages(await file.text())
      if (!window.confirm(`Replace all ${snapshot.messages.length} current messages with ${messages.length} imported messages? Export a backup first if needed.`)) return
      if (await persist(messages, snapshot.revision)) setNotice('Messages imported.')
    } catch (failure) {
      setError(`Import failed. Existing messages were not changed. ${errorText(failure)}`)
    }
  }

  function touchEnd(event: TouchEvent<HTMLElement>, index: number) {
    const start = touchStart.current
    touchStart.current = null
    if (!start || reordering || !snapshot || busyRef.current) return
    const touch = event.changedTouches[0]
    const dx = touch.clientX - start.x
    const dy = touch.clientY - start.y
    if (Math.abs(dx) < 80 || Math.abs(dx) < Math.abs(dy) * 1.5) return
    if (dx > 0) setShareMessage(snapshot.messages[index])
    else openEditor(index)
  }

  return (
    <main className="app">
      <header className="app-header">
        <img src={`${import.meta.env.BASE_URL}icon-192.png`} width="48" height="48" alt="" />
        <h1>Message Reuse</h1>
      </header>
      {error && <div className="alert error" role="alert">{error}</div>}
      {draftWarning && <div className="alert error" role="alert">{draftWarning}</div>}
      {notice && <div className="alert" role="status">{notice}</div>}
      {!snapshot && (error
        ? <button type="button" disabled={busy} onClick={reload}>Retry loading messages</button>
        : <p role="status">Loading messages…</p>)}
      {snapshot && editor ? (
        <section>
          <div className="section-heading">
            <h2>{editor.index === null ? 'New message' : 'Edit message'}</h2>
            <button type="button" className="secondary" disabled={busy} onClick={leaveEditor}>Back</button>
          </div>
          {editor.revision !== snapshot.revision && (
            <p className="error">Messages changed since this draft was opened. Your draft is preserved.</p>
          )}
          <form onSubmit={saveEditor}>
            <label htmlFor="title">Title (optional)</label>
            <input id="title" disabled={busy} value={editor.draft.title} onChange={(event) => changeDraft({ ...editor.draft, title: event.target.value })} />
            <label htmlFor="text">Message text</label>
            <textarea id="text" disabled={busy} rows={10} value={editor.draft.text} onChange={(event) => changeDraft({ ...editor.draft, text: event.target.value })} />
            <p className="hint">#TIME: local time · #DATE: local date · #GEO: current location</p>
            <div className="actions">
              <button type="submit" disabled={busy || equal(editor.draft, editor.original)}>Save</button>
              <button type="button" className="secondary" disabled={busy || !editor.undo.length} onClick={undo}>Undo</button>
              <button type="button" className="secondary" disabled={busy || !editor.redo.length} onClick={redo}>Redo</button>
              <button type="button" className="secondary" disabled={busy} onClick={saveAsNew}>Save as new</button>
            </div>
          </form>
        </section>
      ) : snapshot && (
        <>
          <div className="actions toolbar">
            <button type="button" disabled={busy} onClick={() => openEditor(null)}>Add message</button>
            <button type="button" className="secondary" disabled={busy} onClick={() => setReordering(!reordering)}>
              {reordering ? 'Done reordering' : 'Reorder'}
            </button>
            <details>
              <summary>More</summary>
              <div className="menu">
                <button type="button" disabled={busy} onClick={() => fileInput.current?.click()}>Import messages</button>
                <button type="button" disabled={busy} onClick={() => {
                  try { downloadMessages(snapshot.messages) }
                  catch { setError('Could not export messages. Please try again.') }
                }}>Export messages</button>
                <button type="button" onClick={() => setFeedback('')}>Feedback</button>
                <button type="button" onClick={() => setInfo(true)}>Info</button>
                <button type="button" disabled={busy} onClick={reload}>Reload messages</button>
              </div>
            </details>
            <input ref={fileInput} type="file" accept=".json,application/json" hidden onChange={importFile} />
          </div>
          <p className="hint">{reordering
            ? 'Drag with a mouse or use the move buttons to change the order.'
            : 'Swipe left to edit or right to share, or use the message buttons.'}</p>
          {snapshot.messages.length === 0 && <p>No messages yet. Select Add message to create one.</p>}
          <ul className="messages">
            {snapshot.messages.map((message, index) => (
              <li key={index} draggable={reordering && !busy}
                onDragStart={() => { dragIndex.current = index }}
                onDragOver={(event) => { if (reordering) event.preventDefault() }}
                onDrop={(event) => { event.preventDefault(); if (dragIndex.current !== null) void move(dragIndex.current, index); dragIndex.current = null }}
                onDragEnd={() => { dragIndex.current = null }}
                onTouchStart={(event) => { const touch = event.touches[0]; touchStart.current = { x: touch.clientX, y: touch.clientY } }}
                onTouchEnd={(event) => touchEnd(event, index)}>
                {message.title && <h2>{message.title}</h2>}
                <p className="message-text">{message.text}</p>
                <div className="actions">
                  {reordering ? (
                    <>
                      <button type="button" className="secondary" disabled={busy || index === 0} onClick={() => move(index, index - 1)} aria-label={`Move ${message.title || `message ${index + 1}`} up`}>Move up</button>
                      <button type="button" className="secondary" disabled={busy || index === snapshot.messages.length - 1} onClick={() => move(index, index + 1)} aria-label={`Move ${message.title || `message ${index + 1}`} down`}>Move down</button>
                    </>
                  ) : (
                    <>
                      <button type="button" disabled={busy} onClick={() => setShareMessage(message)}>Share</button>
                      <button type="button" className="secondary" disabled={busy} onClick={() => openEditor(index)}>Edit</button>
                      <button type="button" className="secondary" disabled={busy} onClick={() => remove(index)}>Delete</button>
                    </>
                  )}
                </div>
              </li>
            ))}
          </ul>
        </>
      )}
      {shareMessage && <ShareDialog message={shareMessage} onClose={() => setShareMessage(null)} />}
      {feedback !== null && (
        <Modal title="Feedback" onClose={() => setFeedback(null)}>
          <label htmlFor="feedback">Your feedback</label>
          <textarea id="feedback" rows={5} value={feedback} onChange={(event) => setFeedback(event.target.value)} />
          <p>Your text will be opened in your email app.</p>
          <div className="actions">
            <a className="button" href={`mailto:app.feedback@live.at?subject=${encodeURIComponent('Message reuse web')}&body=${encodeURIComponent(feedback)}`}>Open email</a>
            <button type="button" className="secondary" onClick={() => setFeedback(null)}>Close</button>
          </div>
        </Modal>
      )}
      {info && (
        <Modal title="About" onClose={() => setInfo(false)}>
          <p>Message Reuse by S. Albert. Messages are stored in this browser.</p>
          <button type="button" className="secondary" onClick={() => setInfo(false)}>Close</button>
        </Modal>
      )}
    </main>
  )
}

export default App
