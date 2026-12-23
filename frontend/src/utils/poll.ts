export function createPoller(
  fn: () => Promise<boolean>,
  interval: number = 2000
): { stop: () => void } {
  let timer: number | null = null
  let stopped = false

  async function run() {
    if (stopped) return
    try {
      const shouldContinue = await fn()
      if (shouldContinue && !stopped) {
        timer = window.setTimeout(run, interval)
      }
    } catch (e) {
      stopped = true
    }
  }

  run()

  return {
    stop() {
      stopped = true
      if (timer) clearTimeout(timer)
    }
  }
}