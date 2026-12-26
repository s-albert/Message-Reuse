import { useEffect, useRef, useState } from 'react'
import { formatMessage, mapsLink } from './messages'
import type { Message } from './messages'
import { Modal } from './Modal'

interface ShareDialogProps {
  message: Message
  onClose: () => void
}

export function ShareDialog({ message, onClose }: ShareDialogProps) {
  const needsLocation = message.text.includes('#GEO')
  const [location, setLocation] = useState<{ link: string; timestamp: number }>()
  const [pending, setPending] = useState(false)
  const [error, setError] = useState('')
  const [copied, setCopied] = useState(false)
  const [preview, setPreview] = useState(() => needsLocation ? '' : formatMessage(message.text, new Date()))
  const cancelLookup = useRef<(() => void) | null>(null)

  useEffect(() => () => cancelLookup.current?.(), [])

  function getLocation() {
    if (cancelLookup.current) return
    if (!navigator.geolocation) {
      setError('Location is unavailable in this browser. The message was not shared.')
      return
    }
    setError('')
    setPending(true)
    let active = true
    let watchId: number | undefined
    let timer: ReturnType<typeof setTimeout>
    const stop = () => {
      active = false
      if (watchId !== undefined) navigator.geolocation.clearWatch(watchId)
      clearTimeout(timer)
      cancelLookup.current = null
    }
    cancelLookup.current = stop
    const fail = (text: string) => {
      if (!active) return
      stop()
      setPending(false)
      setError(text)
    }
    timer = setTimeout(() => fail('No current location was found. The message was not shared.'), 30000)
    try {
      watchId = navigator.geolocation.watchPosition(
        (position) => {
          if (!active || Date.now() - position.timestamp > 60000) return
          const link = mapsLink(position.coords.latitude, position.coords.longitude)
          stop()
          setPending(false)
          setLocation({ link, timestamp: position.timestamp })
          setPreview(formatMessage(message.text, new Date(), undefined, link))
        },
        (failure) => fail(failure.code === failure.PERMISSION_DENIED
          ? 'Location permission was denied. The message was not shared.'
          : 'Could not get your location. The message was not shared.'),
        { maximumAge: 0, timeout: 30000 },
      )
    } catch {
      fail('Location is unavailable. The message was not shared.')
    }
  }

  function expanded(): string | null {
    if (needsLocation && (!location || Date.now() - location.timestamp > 60000)) {
      setLocation(undefined)
      setPreview('')
      setError('The location is no longer current. Get your location again before sharing.')
      return null
    }
    return formatMessage(message.text, new Date(), undefined, location?.link)
  }

  async function share() {
    const text = expanded()
    if (text === null) return
    setPreview(text)
    setError('')
    try {
      await navigator.share({ title: message.title, text })
      onClose()
    } catch (failure) {
      if (failure instanceof DOMException && failure.name === 'AbortError') return
      setError('Sharing failed. You can copy the message instead.')
    }
  }

  async function copy() {
    const text = expanded()
    if (text === null) return
    setPreview(text)
    setError('')
    try {
      if (!navigator.clipboard?.writeText) throw new Error('Clipboard unavailable')
      await navigator.clipboard.writeText(text)
      setCopied(true)
    } catch {
      setError('Could not copy automatically. Select and copy the text below.')
    }
  }

  const ready = !needsLocation || location !== undefined
  return (
    <Modal title="Share message" onClose={onClose}>
      {needsLocation && !ready && (
        <p>To replace #GEO, get your current location. It is not saved by this app.</p>
      )}
      {needsLocation && !ready && (
        <button type="button" disabled={pending} onClick={getLocation}>
          {pending ? 'Getting location…' : 'Get location'}
        </button>
      )}
      {error && <p className="error" role="alert">{error}</p>}
      {ready && (
        <>
          <label htmlFor="share-preview">Message to share</label>
          <textarea id="share-preview" readOnly rows={5} value={preview} />
          {copied && <p role="status">Copied to clipboard.</p>}
          <div className="actions">
            {typeof navigator.share === 'function' && <button type="button" onClick={share}>Share</button>}
            <button type="button" onClick={copy}>Copy</button>
          </div>
        </>
      )}
      <div className="actions"><button type="button" className="secondary" onClick={onClose}>Close</button></div>
    </Modal>
  )
}
