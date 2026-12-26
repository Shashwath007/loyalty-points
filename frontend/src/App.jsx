import { useEffect, useState } from 'react'
import { getHealth } from './api.js'

// The text for each state of the connection, like a dict in Python.
const STATUS_TEXT = {
  checking: 'Checking API...',
  connected: 'API connected',
  unreachable: 'API not reachable',
}

// A component is a function that returns what should be on the page. Its name starts with a capital
// letter, and it is used like an HTML tag: <App />.
//
// The HTML-like code it returns is called JSX. It is not a text, as in a Jinja template, but real
// code that is checked when we build. Curly braces put a JavaScript value into it, like {{ ... }} in
// Jinja. A CSS class is written className, because "class" already has a meaning in JavaScript.
export default function App() {
  // State is what a component remembers. useState gives back the current value and a function to
  // change it. WHY not a normal variable: React would not notice the change. When we call
  // setStatus, React runs App again and updates the page.
  const [status, setStatus] = useState('checking')

  // An effect is work that reaches outside the component, such as a network request.
  // WHY it is not directly in the function: App runs again after every change of state, so the
  // request would be sent again and again. The empty list [] at the end means "only once, when the
  // component appears".
  useEffect(() => {
    // An AbortController can cancel a request.
    const controller = new AbortController()

    getHealth(controller.signal)
      .then(() => setStatus('connected'))
      .catch(() => {
        // Cancelling also ends up here, because it makes fetch throw. That does not mean that the
        // API is down, so we ignore it.
        if (!controller.signal.aborted) {
          setStatus('unreachable')
        }
      })

    // React calls the function that we return here when the component goes away.
    // WHY we cancel: nobody needs the answer any more, and an old answer must not change the page.
    return () => controller.abort()
  }, [])

  return (
    <>
      <header className="header">
        <h1>Loyalty Points</h1>
        {/* role="status" makes screen readers say the new text when it changes. */}
        <p className={`status status-${status}`} role="status">
          {STATUS_TEXT[status]}
        </p>
      </header>

      <main className="main">
        {/* "a && b" shows b only if a is true. */}
        {status === 'unreachable' && (
          <p className="hint">
            Please check that the backend is running on port 8080, then reload this page.
          </p>
        )}
      </main>
    </>
  )
}
