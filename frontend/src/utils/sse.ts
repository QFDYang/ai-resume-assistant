import { fetchEventSource } from '@microsoft/fetch-event-source'

export interface SseOptions {
  url: string
  token: string
  onMessage: (data: string) => void
  onDone: () => void
  onError: (msg: string) => void
  onClose: () => void
  onRetry?: () => void
}

export function connectSse(opts: SseOptions): AbortController {
  const ctrl = new AbortController()
  let retryCount = 0
  const maxRetry = 3

  fetchEventSource(opts.url, {
    method: 'GET',
    headers: {
      Authorization: `Bearer ${opts.token}`,
      Accept: 'text/event-stream'
    },
    signal: ctrl.signal,
    onmessage(ev) {
      if (ev.event === 'done') {
        opts.onDone()
        return
      }
      if (ev.event === 'error') {
        opts.onError(ev.data)
        return
      }
      opts.onMessage(ev.data)
    },
    onclose() {
      opts.onClose()
    },
    onerror(err) {
      retryCount++
      if (retryCount > maxRetry) {
        opts.onError('连接断开，已超过最大重试次数')
        ctrl.abort()
        return
      }
      opts.onRetry?.()
    }
  })

  return ctrl
}