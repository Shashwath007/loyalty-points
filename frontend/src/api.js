// The only file that talks to the backend.

// Everything that starts with VITE_ ends up in the browser, so never put a secret there.
const API_URL = import.meta.env.VITE_API_URL ?? 'http://localhost:8080'

export const SWAGGER_URL = `${API_URL}/swagger-ui.html`

// Carries the status and the field errors of the backend's error format.
export class ApiRequestError extends Error {
  constructor(message, status = null, fieldErrors = []) {
    super(message)
    this.name = 'ApiRequestError'
    // null if there was no answer.
    this.status = status
    // [{ field, message }]
    this.fieldErrors = fieldErrors
  }
}

// 'checking', 'connected' or 'unreachable'. Every request updates it, so the header needs no
// polling.
let apiStatus = 'checking'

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

export function subscribeToApiStatus(listener) {
  statusListeners.add(listener)
  return () => statusListeners.delete(listener)
}

// For "Try again": back to 'checking' until the next request has finished.
export function forgetApiStatus() {
  setApiStatus('checking')
}

async function request(path, options = {}) {
  let response
  try {
    response = await fetch(`${API_URL}${path}`, options)
  } catch (error) {
    // Cancelled on purpose. This says nothing about the backend, so the status stays as it is.
    if (options.signal?.aborted) {
      throw error
    }
    // The browser does not tell whether the backend is down or CORS blocked the answer, so name the
    // most likely reason.
    setApiStatus('unreachable')
    throw new ApiRequestError(
      'The API cannot be reached. Please check that the backend is running on port 8080.',
    )
  }

  // Any answer counts, including a 404 or a 409: only a running backend can send one.
  setApiStatus('connected')

  let body = null
  try {
    body = await response.json()
  } catch (error) {
    if (options.signal?.aborted) {
      throw error
    }
    // Not JSON, for example an HTML error page. body stays null.
  }

  if (!response.ok) {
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

export function getHealth(signal) {
  return request('/api/health', { signal })
}

export function getCustomers(signal) {
  return request('/api/customers', { signal })
}

// The id comes from the address bar, so encode it. A "/" or "?" would otherwise change the
// endpoint.
export function getCustomer(id, signal) {
  return request(`/api/customers/${encodeURIComponent(id)}`, { signal })
}

// One page of the history, newest first. Pages start at 0.
export function getTransactions(id, page, signal) {
  return request(
    `/api/customers/${encodeURIComponent(id)}/points/transactions?page=${page}&size=10`,
    { signal },
  )
}

// Takes no signal, because a POST must never be cancelled (see useApiForm.js).
function post(path, data) {
  return request(path, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(data),
  })
}

export function createCustomer(customer) {
  return post('/api/customers', customer)
}

// change is { points, description }. Returns { transaction, balance, tier }.
export function earnPoints(id, change) {
  return post(`/api/customers/${encodeURIComponent(id)}/points/earn`, change)
}

export function redeemPoints(id, change) {
  return post(`/api/customers/${encodeURIComponent(id)}/points/redeem`, change)
}
