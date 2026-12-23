import { ref, onUnmounted } from 'vue'

export function usePolling(fn: () => Promise<boolean>, interval: number = 2000) {
  const isPolling = ref(false)
  let timer: number | null = null
  let stopped = false

  async function run() {
    if (stopped) return
    try {
      const shouldContinue = await fn()
      if (shouldContinue && !stopped) {
        timer = window.setTimeout(run, interval)
      } else {
        isPolling.value = false
      }
    } catch {
      isPolling.value = false
      stopped = true
    }
  }

  function start() {
    stop()
    stopped = false
    isPolling.value = true
    run()
  }

  function stop() {
    stopped = true
    isPolling.value = false
    if (timer) {
      clearTimeout(timer)
      timer = null
    }
  }

  onUnmounted(() => {
    stop()
  })

  return { start, stop, isPolling }
}