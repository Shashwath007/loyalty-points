import { useEffect, useState } from 'react'
import { getHealth } from './api.js'
import CustomerList from './components/CustomerList.jsx'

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

  // Counts how often the user pressed "Try again".
  // WHY this lives here and not in CustomerList: the header and the list both have to start again,
  // so that they always agree. The list cannot reach the header, because data only flows down, from
  // a parent to its children. So the state belongs in the closest parent of both, which is App.
  // React calls this "lifting state up".
  const [attempt, setAttempt] = useState(0)

  // App gives this function to the list, and the button calls it.
  function retry() {
    setStatus('checking')
    // The new value depends on the old one, so we give React a small function, like a lambda.
    setAttempt((previous) => previous + 1)
  }

  // An effect is work that reaches outside the component, such as a network request.
  // WHY it is not directly in the function: App runs again after every change of state, so the
  // request would be sent again and again. The list [attempt] at the end means "when the component
  // appears, and again each time attempt changes".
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

    // React calls the function that we return here when the component goes away, and also before the
    // effect runs again.
    // WHY we cancel: nobody needs the answer any more, and an old answer must not change the page.
    return () => controller.abort()
  }, [attempt])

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
        {/*
          A component with a new key is a new component for React. So after "Try again", the old list
          goes away and a fresh one appears, which starts with "Loading customers..." and loads again.
        */}
        <CustomerList key={attempt} onRetry={retry} />
      </main>
    </>
  )
}
