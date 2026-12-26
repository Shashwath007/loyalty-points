import { useEffect, useState } from 'react'

const LOADING = { state: 'loading' }

// Loads data and returns one of these, together with reload():
//   { state: 'loading' }
//   { state: 'loaded', data, outdated, refreshing }
//   { state: 'error', error }
//
// reload() keeps the old data on the page, so that a form does not lose its input. If it fails,
// "outdated" is true and "error" is set.
//
// A different load function starts again with 'loading', so callers must keep it stable with
// useCallback. With keepOld, the old data stays and "refreshing" is true until the new data
// arrives.
export function useApiData(load, { keepOld = false } = {}) {
  const [result, setResult] = useState(LOADING)
  const [reloads, setReloads] = useState(0)

  useEffect(() => {
    const controller = new AbortController()

    // Answers can arrive out of order. A late answer for the previous customer must not replace the
    // data of the current one.
    load(controller.signal)
      .then((data) => {
        if (!controller.signal.aborted) {
          setResult({ state: 'loaded', data, outdated: false, refreshing: false, load })
        }
      })
      .catch((error) => {
        if (controller.signal.aborted) {
          return
        }
        setResult((previous) => {
          // Keep data that may stay and mark it as outdated, instead of replacing the page with an
          // error.
          if (previous.state === 'loaded' && (previous.load === load || keepOld)) {
            return { ...previous, outdated: true, error, load }
          }
          return { state: 'error', error, load }
        })
      })

    return () => controller.abort()
  }, [load, keepOld, reloads])

  function reload() {
    setReloads((previous) => previous + 1)
  }

  // Just after "load" changes, the result still belongs to the old function and must not be shown
  // as the new one.
  let current = result
  if (result.load !== load) {
    current =
      keepOld && result.state === 'loaded'
        ? { ...result, outdated: false, refreshing: true }
        : LOADING
  }
  return { ...current, reload }
}
