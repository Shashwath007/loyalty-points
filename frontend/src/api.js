// The only file that knows where the backend is and how to talk to it.
// WHY: if the address or an endpoint changes, there is one place to change, and the components can
// concentrate on what the user sees.

// Vite fills in import.meta.env, a bit like os.environ.get("VITE_API_URL", "http://...") in Python.
// "??" means: use the right side if the left side is missing.
// WHY a setting: the real website will talk to a different address than our laptop.
// Everything that starts with VITE_ ends up in the browser, where anyone can read it. So never put
// a password in such a setting.
const API_URL = import.meta.env.VITE_API_URL ?? 'http://localhost:8080'

// Asks the backend whether it is running.
//
// fetch is built into the browser and sends an HTTP request, like httpx.get(...) in Python.
// It does not return the answer itself but a Promise, which means "the answer will come later".
// "await" waits for it, and the page stays usable in the meantime. async and await work almost as
// they do in Python.
//
// "signal" lets the caller cancel the request. App.jsx explains why we need that.
export async function getHealth(signal) {
  // The backticks make a text with values in it, like an f-string in Python.
  const response = await fetch(`${API_URL}/api/health`, { signal })

  // WHY we check this ourselves: fetch only throws if there is no answer that we may read, for
  // example because the backend is not running or CORS refuses us. A 404 or a 500 is also an
  // answer, so for fetch everything went fine. requests and httpx behave the same way, and there
  // you would call response.raise_for_status().
  // response.ok is true for every status from 200 to 299.
  if (!response.ok) {
    throw new Error(`The API answered with status ${response.status}`)
  }

  // Reading the body takes time too, so this is also a Promise.
  return response.json()
}
