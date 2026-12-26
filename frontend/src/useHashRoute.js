import { useSyncExternalStore } from 'react'

function subscribe(onChange) {
  window.addEventListener('hashchange', onChange)
  return () => window.removeEventListener('hashchange', onChange)
}

function getRoute() {
  return window.location.hash.slice(1) || '/'
}

// The current route from the part of the address after the #, such as "/" or "/customers/1". The
// server never sees that part, so this works on any web server without rewrite rules. Two pages do
// not need a router library.
export function useHashRoute() {
  return useSyncExternalStore(subscribe, getRoute)
}
