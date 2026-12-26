import { useSyncExternalStore } from 'react'

// A custom hook is a normal function that uses other hooks, such as useState or useEffect. Its name
// must start with "use", so that React and the linter know that the rules for hooks apply to it.
// WHY: a component can use the logic in one line, and does not need to know how it works.

// Asks the browser to call "onChange" each time the part after # changes. The function that we
// return stops this again. React calls both for us.
function subscribe(onChange) {
  window.addEventListener('hashchange', onChange)
  return () => window.removeEventListener('hashchange', onChange)
}

// "#/customers/1" becomes "/customers/1". Without any #, we are on the start page.
function getRoute() {
  return window.location.hash.slice(1) || '/'
}

// Returns the current page of the app, taken from the address:
//   http://localhost:5173/#/              gives "/"             (the list)
//   http://localhost:5173/#/customers/1   gives "/customers/1"  (one customer)
//
// WHY the page is in the address and not in useState: the browser then does a lot of work for us.
// The Back button works, reloading keeps the page, and a link can be sent to somebody else.
// WHY after a #: the browser never sends that part to the server and does not load a new page when
// it changes. So this works on every web server without any setup.
//
// WHY no router library: we have two pages, and these few lines are enough for them. A library pays
// off with many pages, or with pages inside other pages.
//
// useSyncExternalStore is made for values that live outside React, here in the address bar. It
// reads the value with getRoute, and runs the component again when subscribe reports a change.
export function useHashRoute() {
  return useSyncExternalStore(subscribe, getRoute)
}
