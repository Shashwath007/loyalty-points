import { useCallback, useEffect, useRef, useState, useSyncExternalStore } from 'react'
import {
  forgetApiStatus,
  getApiStatus,
  getHealth,
  subscribeToApiStatus,
  SWAGGER_URL,
} from './api.js'
import CustomerDetail from './components/CustomerDetail.jsx'
import CustomerList from './components/CustomerList.jsx'
import { useHashRoute } from './useHashRoute.js'

const STATUS_TEXT = {
  checking: 'Checking API...',
  connected: 'API connected',
  unreachable: 'API not reachable',
}

// Accepts any id, not only digits, so that the backend can explain what is wrong with it.
const CUSTOMER_ROUTE = /^\/customers\/([^/]+)$/

export default function App() {
  const status = useSyncExternalStore(subscribeToApiStatus, getApiStatus)

  const route = useHashRoute()

  // Counts the clicks on "Try again". It lives here, because the header and the page both have to
  // start again.
  const [attempt, setAttempt] = useState(0)

  function retry() {
    forgetApiStatus()
    setAttempt((previous) => previous + 1)
  }

  // Identifies what is on the screen. Changes with the route and with "Try again".
  const view = `${route} ${attempt}`

  // The page "Page not found." loads nothing, so without this request the header would stay on
  // "Checking API...".
  useEffect(() => {
    const controller = new AbortController()

    // api.js has already noted the result.
    getHealth(controller.signal).catch(() => {})

    return () => controller.abort()
  }, [view])

  const firstView = useRef(view)
  const hasMoved = useRef(false)

  const handleHeading = useCallback(
    (heading) => {
      if (heading === null) {
        return
      }
      document.title = `${heading.textContent} - Loyalty Points`

      if (view !== firstView.current) {
        hasMoved.current = true
      }
      // Only a part of the page is replaced, so move the focus to the new heading for screen
      // readers. Not on the first load, which the browser announces itself, and not if the user has
      // already moved on to another element.
      if (hasMoved.current && document.activeElement === document.body) {
        heading.focus()
      }
    },
    [view],
  )

  return (
    <>
      <header className="header">
        <h1>Loyalty Points</h1>
        <p className={`status status-${status}`} role="status">
          {STATUS_TEXT[status]}
        </p>
      </header>

      <main className="main">
        {/* The key gives every view a fresh page that loads its own data. */}
        <Page key={view} route={route} onHeading={handleHeading} onRetry={retry} />
      </main>

      <footer className="footer">
        <a href={SWAGGER_URL}>API documentation</a>
      </footer>
    </>
  )
}

function Page({ route, onHeading, onRetry }) {
  if (route === '/') {
    return <CustomerList onHeading={onHeading} onRetry={onRetry} />
  }

  const match = route.match(CUSTOMER_ROUTE)
  if (match) {
    return <CustomerDetail id={match[1]} onHeading={onHeading} onRetry={onRetry} />
  }

  return (
    <>
      <h2 ref={onHeading} tabIndex={-1} className="page-heading">
        Page not found.
      </h2>
      <p className="message">
        <a href="#/">Back to all customers</a>
      </p>
    </>
  )
}
