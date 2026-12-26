import { useEffect, useState } from 'react'

const LOADING = { state: 'loading' }

// Loads data from the API for a component. useHashRoute.js explains what a custom hook is.
// WHY a hook: the list and the detail page load different data in exactly the same way.
//
// It returns one of these objects:
//   { state: 'loading' }
//   { state: 'loaded', data, outdated }
//   { state: 'error', error }
// WHY one object and not three separate values: only one of them can be true at a time, and this way
// we cannot mix them up by mistake.
//
// The object also has a function reload(), which loads the data again. The old data stays on the
// page until the new data is there. WHY: if we went back to "loading", the page would flicker, and a
// form on it would go away together with its message and everything the user typed.
//
// "load" is a function that gets a signal and returns a Promise, such as getCustomers. When a
// different function is passed, the hook loads again. So a function that is written inside a
// component needs useCallback, see CustomerDetail.jsx.
export function useApiData(load) {
  const [result, setResult] = useState(LOADING)
  // Counts the calls of reload(). A new number makes the effect below run again.
  const [reloads, setReloads] = useState(0)

  // App.jsx explains effects and the AbortController.
  useEffect(() => {
    const controller = new AbortController()

    // WHY we check "aborted": answers do not always arrive in the order in which we asked. Somebody
    // clicks on customer 1 and quickly on customer 2. If answer 1 is slow, it arrives last. Without
    // cancelling, it would replace answer 2, and the page would show the points of the wrong person.
    load(controller.signal)
      .then((data) => {
        if (!controller.signal.aborted) {
          setResult({ state: 'loaded', data, outdated: false, load })
        }
      })
      .catch((error) => {
        if (controller.signal.aborted) {
          return
        }
        setResult((previous) => {
          // If only a reload failed, we keep the old data and mark it. WHY: an error would replace
          // the whole page. The component can tell the user that the data may be old.
          if (previous.state === 'loaded' && previous.load === load) {
            return { ...previous, outdated: true }
          }
          return { state: 'error', error, load }
        })
      })

    return () => controller.abort()
  }, [load, reloads])

  function reload() {
    setReloads((previous) => previous + 1)
  }

  // Each result remembers which function it came from. WHY: just after "load" changes, we still hold
  // the result of the old one. It must not be shown as if it belonged to the new one.
  const current = result.load === load ? result : LOADING
  return { ...current, reload }
}
