// The only file that knows where the backend is and how to talk to it.
// WHY: if the address or an endpoint changes, there is one place to change, and the components can
// concentrate on what the user sees.

// Vite fills in import.meta.env, a bit like os.environ.get("VITE_API_URL", "http://...") in Python.
// "??" means: use the right side if the left side is missing.
// WHY a setting: the real website will talk to a different address than our laptop.
// Everything that starts with VITE_ ends up in the browser, where anyone can read it. So never put
// a password in such a setting.
const API_URL = import.meta.env.VITE_API_URL ?? 'http://localhost:8080'

// The page of the backend where every endpoint can be tried out (Swagger, see step 13).
export const SWAGGER_URL = `${API_URL}/swagger-ui.html`

// Our own kind of error, like "class ApiRequestError(Exception)" in Python.
// WHY: a normal Error only has a message. A form also needs to know which field was wrong, so we
// keep the useful parts of the error JSON that our backend sends.
export class ApiRequestError extends Error {
  constructor(message, status = null, fieldErrors = []) {
    // super(...) calls the constructor of Error, like super().__init__(message) in Python.
    super(message)
    this.name = 'ApiRequestError'
    // For example 404 or 409. It is null if there was no answer at all.
    this.status = status
    // A list such as [{ field: 'email', message: 'must not be blank' }].
    this.fieldErrors = fieldErrors
  }
}

// What we know about the backend: 'checking' (no request has finished yet), 'connected' or
// 'unreachable'. The header shows it.
// WHY it is here and not in a component: every request goes through this file. So the header can
// follow all of them, and the pages and forms do not have to report anything.
// WHY no timer that asks again and again: it would keep the backend and the phone busy all day. The
// status is as new as the last request, and that is the moment when it matters to the user.
let apiStatus = 'checking'

// The functions that want to know about a change. A Set is like a set in Python.
const statusListeners = new Set()

function setApiStatus(newStatus) {
  if (newStatus === apiStatus) {
    return
  }
  apiStatus = newStatus
  for (const listener of statusListeners) {
    listener()
  }
}

export function getApiStatus() {
  return apiStatus
}

// Calls "listener" after each change. The function that we return stops this again.
export function subscribeToApiStatus(listener) {
  statusListeners.add(listener)
  return () => statusListeners.delete(listener)
}

// For "Try again": show "Checking API..." until the next request has finished.
export function forgetApiStatus() {
  setApiStatus('checking')
}

// Sends one request and returns the JSON of the answer. Every call in this file uses it.
// WHY one helper: all calls then handle errors in the same way, and we cannot forget it in one.
// There is no "export" in front, so other files cannot use it, like a _private function in Python.
//
// fetch is built into the browser and sends an HTTP request, like httpx.get(...) in Python.
// It does not return the answer itself but a Promise, which means "the answer will come later".
// "await" waits for it, and the page stays usable in the meantime. async and await work almost as
// they do in Python.
//
// "options" goes straight to fetch. It can hold a "signal", which lets the caller cancel the
// request. App.jsx explains why we need that.
async function request(path, options = {}) {
  let response
  try {
    // The backticks make a text with values in it, like an f-string in Python.
    response = await fetch(`${API_URL}${path}`, options)
  } catch (error) {
    // A cancelled request also ends up here. We pass that error on unchanged, so its name is still
    // "AbortError". WHY: somebody cancelled it on purpose, so it must not look like a problem.
    // It also says nothing about the backend, so the status stays as it is.
    if (options.signal?.aborted) {
      throw error
    }
    // Otherwise there was no answer that we may read: the backend is not running, or CORS refuses
    // us. The browser does not tell us which one, so we name the most likely reason.
    setApiStatus('unreachable')
    throw new ApiRequestError(
      'The API cannot be reached. Please check that the backend is running on port 8080.',
    )
  }

  // We have an answer. WHY we do not look at its status first: a 404 or a 409 is also an answer.
  // Only a running backend can tell us that a customer does not exist or has too few points.
  setApiStatus('connected')

  let body = null
  try {
    // Reading the body takes time too, so this is also a Promise.
    body = await response.json()
  } catch (error) {
    // Cancelled while we were reading.
    if (options.signal?.aborted) {
      throw error
    }
    // The answer was not JSON, for example an HTML error page. body stays null.
  }

  // WHY we check this ourselves: for fetch, a 404 or a 500 is also an answer, so it does not throw.
  // requests and httpx behave the same way, and there you would call response.raise_for_status().
  // response.ok is true for every status from 200 to 299.
  if (!response.ok) {
    // "body?.message" is safe if body is null. body.message would crash then.
    if (typeof body?.message === 'string') {
      throw new ApiRequestError(body.message, response.status, body.fieldErrors ?? [])
    }
    throw new ApiRequestError(
      `Something went wrong. The API answered with status ${response.status}.`,
      response.status,
    )
  }
  if (body === null) {
    throw new ApiRequestError('The API sent an answer that we cannot read.', response.status)
  }

  return body
}

// Asks the backend whether it is running.
export function getHealth(signal) {
  return request('/api/health', { signal })
}

// Returns a list of all customers.
export function getCustomers(signal) {
  return request('/api/customers', { signal })
}

// Returns one customer.
// WHY encodeURIComponent: the id comes from the address bar, where anybody can type anything. A
// character such as "/" or "?" would otherwise change which address we call. It works like
// urllib.parse.quote(id, safe="") in Python.
export function getCustomer(id, signal) {
  return request(`/api/customers/${encodeURIComponent(id)}`, { signal })
}

// Returns one page of the points history, newest first:
// { content, page, size, totalElements, totalPages }. The backend counts pages from 0.
// WHY pages: a loyal customer can have thousands of entries, and nobody reads them all at once.
export function getTransactions(id, page, signal) {
  return request(
    `/api/customers/${encodeURIComponent(id)}/points/transactions?page=${page}&size=10`,
    { signal },
  )
}

// Sends data as JSON, like httpx.post(url, json=data) in Python.
// WHY the header: without it, the backend does not know that the text is JSON, and refuses it.
// WHY no signal: a POST must not be cancelled, see useApiForm.js.
function post(path, data) {
  return request(path, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    // Turns the object into text, like json.dumps(data).
    body: JSON.stringify(data),
  })
}

// Registers a customer. customer is { name, email }. Returns the new customer with its id.
export function createCustomer(customer) {
  return post('/api/customers', customer)
}

// Adds points. change is { points, description }. Returns { transaction, balance, tier }.
export function earnPoints(id, change) {
  return post(`/api/customers/${encodeURIComponent(id)}/points/earn`, change)
}

// Spends points. It takes and returns the same as earnPoints.
export function redeemPoints(id, change) {
  return post(`/api/customers/${encodeURIComponent(id)}/points/redeem`, change)
}
