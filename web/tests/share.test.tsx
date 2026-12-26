// @vitest-environment jsdom
import { cleanup, render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { ShareDialog } from '../src/ShareDialog'

beforeEach(() => {
  HTMLDialogElement.prototype.showModal = function () { this.open = true }
  HTMLDialogElement.prototype.close = function () { this.open = false }
})

afterEach(() => {
  cleanup()
  vi.restoreAllMocks()
  vi.unstubAllGlobals()
})

describe('sharing location', () => {
  it('never shares an unresolved location after permission denial', async () => {
    const share = vi.fn()
    Object.defineProperty(navigator, 'share', { configurable: true, value: share })
    Object.defineProperty(navigator, 'geolocation', { configurable: true, value: {
      watchPosition: (_success: PositionCallback, failure: PositionErrorCallback) => {
        queueMicrotask(() => failure({ code: 1, PERMISSION_DENIED: 1 } as GeolocationPositionError))
        return 42
      },
      clearWatch: vi.fn(),
    } })
    const user = userEvent.setup()
    render(<ShareDialog message={{ title: '', text: 'Meet #GEO' }} onClose={() => {}} />)
    expect(screen.queryByRole('button', { name: 'Share' })).toBeNull()
    await user.click(screen.getByRole('button', { name: 'Get location' }))
    expect((await screen.findByRole('alert')).textContent).toContain('not shared')
    expect(share).not.toHaveBeenCalled()
  })

  it('uses a fresh fix and stops watching before sharing', async () => {
    const share = vi.fn().mockResolvedValue(undefined)
    const clearWatch = vi.fn()
    Object.defineProperty(navigator, 'share', { configurable: true, value: share })
    Object.defineProperty(navigator, 'geolocation', { configurable: true, value: {
      watchPosition: (success: PositionCallback) => {
        queueMicrotask(() => success({
          timestamp: Date.now(), coords: { latitude: 48.2, longitude: 16.3 },
        } as GeolocationPosition))
        return 42
      },
      clearWatch,
    } })
    const user = userEvent.setup()
    render(<ShareDialog message={{ title: 'Meeting', text: '#GEO and #GEO' }} onClose={() => {}} />)
    await user.click(screen.getByRole('button', { name: 'Get location' }))
    await user.click(await screen.findByRole('button', { name: 'Share' }))
    await waitFor(() => expect(share).toHaveBeenCalledOnce())
    expect(clearWatch).toHaveBeenCalledWith(42)
    expect(share.mock.calls[0][0]).toEqual({
      title: 'Meeting',
      text: 'https://www.google.com/maps/search/?api=1&query=48.2%2C16.3 and https://www.google.com/maps/search/?api=1&query=48.2%2C16.3',
    })
  })

  it('stops location updates when the dialog is closed', async () => {
    const clearWatch = vi.fn()
    Object.defineProperty(navigator, 'geolocation', { configurable: true, value: {
      watchPosition: vi.fn().mockReturnValue(7),
      clearWatch,
    } })
    const user = userEvent.setup()
    const view = render(<ShareDialog message={{ title: '', text: '#GEO' }} onClose={() => view.unmount()} />)
    await user.click(screen.getByRole('button', { name: 'Get location' }))
    await user.click(screen.getByRole('button', { name: 'Close' }))
    expect(clearWatch).toHaveBeenCalledWith(7)
  })
})
