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

// The text for each state of the connection, like a dict in Python.
const STATUS_TEXT = {
  checking: 'Checking API...',
  connected: 'API connected',
  unreachable: 'API not reachable',
}

// Matches "/customers/1" and remembers the part after the last slash, like re.compile in Python.
// WHY not only digits: for "/customers/abc", the backend can explain what is wrong with it.
const CUSTOMER_ROUTE = /^\/customers\/([^/]+)$/

// A component is a function that returns what should be on the page. Its name starts with a capital
// letter, and it is used like an HTML tag: <App />.
//
// The HTML-like code it returns is called JSX. It is not a text, as in a Jinja template, but real
// code that is checked when we build. Curly braces put a JavaScript value into it, like {{ ... }} in
// Jinja. A CSS class is written className, because "class" already has a meaning in JavaScript.
export default function App() {
  // Whether the backend answers. api.js updates this value after every request.
  // useHashRoute.js explains useSyncExternalStore: it reads a value that lives outside React, and
  // runs App again when the value changes. App then only changes the text in the header. The page
  // below keeps its key, so it is not loaded again and a form keeps what the user typed.
  const status = useSyncExternalStore(subscribeToApiStatus, getApiStatus)

  // Which page the address asks for, such as "/" or "/customers/1".
  const route = useHashRoute()

  // State is what a component remembers. useState gives back the current value and a function to
  // change it. WHY not a normal variable: React would not notice the change. When we call
  // setAttempt, React runs App again and updates the page.
  //
  // This one counts how often the user pressed "Try again".
  // WHY this lives here and not in the pages: the header and the page both have to start again, so
  // that they always agree. A page cannot reach the header, because data only flows down, from a
  // parent to its children. So the state belongs in the closest parent of both, which is App.
  // React calls this "lifting state up".
  const [attempt, setAttempt] = useState(0)

  // App gives this function to the page, and the button calls it.
  function retry() {
    forgetApiStatus()
    // The new value depends on the old one, so we give React a small function, like a lambda.
    setAttempt((previous) => previous + 1)
  }

  // A name for what is on the screen right now. It changes when the user moves to another page and
  // when they press "Try again".
  const view = `${route} ${attempt}`

  // An effect is work that reaches outside the component, such as a network request.
  // WHY it is not directly in the function: App runs again after every change of state, so the
  // request would be sent again and again. The list [view] at the end means "when the component
  // appears, and again each time view changes".
  // WHY we ask at all, although the header follows every request: the page "Page not found." loads
  // nothing, so without this the header would stay on "Checking API...".
  useEffect(() => {
    // An AbortController can cancel a request.
    const controller = new AbortController()

    // We do not need the answer itself, because api.js has already noted whether there was one.
    // WHY the empty catch: without it, the browser would report an error that nobody handled.
    getHealth(controller.signal).catch(() => {})

    // React calls the function that we return here when the component goes away, and also before the
    // effect runs again.
    // WHY we cancel: nobody needs the answer any more, and an old answer must not change the page.
    return () => controller.abort()
  }, [view])

  // A ref is a small box that keeps a value, like state. But changing it does not run App again,
  // because nothing on the page depends on it.
  const firstView = useRef(view)
  const hasMoved = useRef(false)

  // Each page passes this function to its heading as "ref". React then calls it with the real HTML
  // element as soon as the heading is on the page, and with null when it goes away.
  const handleHeading = useCallback(
    (heading) => {
      if (heading === null) {
        return
      }
      // The title of the browser tab. It also appears in the history and in bookmarks.
      document.title = `${heading.textContent} - Loyalty Points`

      if (view !== firstView.current) {
        hasMoved.current = true
      }
      // WHY we move the focus: when a normal website opens a new page, a screen reader starts to read
      // it. Here only a part of the page is replaced, and nobody would tell a blind user about it.
      // WHY not on the very first load: the browser already announces the page then.
      // WHY only if nothing else has the focus (then it is on body): if the user has already moved
      // on with the Tab key while the page was loading, we must not pull them back.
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
        {/* role="status" makes screen readers say the new text when it changes. */}
        <p className={`status status-${status}`} role="status">
          {STATUS_TEXT[status]}
        </p>
      </header>

      <main className="main">
        {/*
          A component with a new key is a new component for React. So after "Try again" or a move to
          another page, the old page goes away and a fresh one appears, which loads its own data.
        */}
        <Page key={view} route={route} onHeading={handleHeading} onRetry={retry} />
      </main>

      {/* For developers: the Swagger page of the backend, where every endpoint can be tried out. */}
      <footer className="footer">
        <a href={SWAGGER_URL}>API documentation</a>
      </footer>
    </>
  )
}

// Chooses the page that belongs to the address, like the list of URL patterns in Django.
function Page({ route, onHeading, onRetry }) {
  if (route === '/') {
    return <CustomerList onHeading={onHeading} onRetry={onRetry} />
  }

  // match is null if the address does not fit. Otherwise match[1] is the part in the brackets.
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
