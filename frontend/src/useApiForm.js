import { useEffect, useRef, useState } from 'react'

const NOTHING_SENT = { sending: false, fieldErrors: {}, error: null, success: null }

const UNCLEAR_MESSAGE =
  'The API did not answer, so it is not clear whether this was saved. ' +
  'Please reload the page and check before you try again.'

// What all forms share: sending, the errors of each field, a general error and a success message.
// useHashRoute.js explains what a custom hook is.
export function useApiForm() {
  const [result, setResult] = useState(NOTHING_SENT)

  // Refs are explained in App.jsx. A form passes formRef to its <form>, so we can find its fields.
  const formRef = useRef(null)
  const isSending = useRef(false)
  const isOnPage = useRef(false)

  useEffect(() => {
    isOnPage.current = true
    return () => {
      isOnPage.current = false
    }
  }, [])

  // After an error, move the focus to the first wrong field.
  // WHY: the user can correct it at once, and a screen reader reads the field with its error.
  // WHY in an effect: it runs after React has updated the page, when the fields are marked as wrong.
  useEffect(() => {
    if (Object.keys(result.fieldErrors).length > 0) {
      formRef.current?.querySelector('[aria-invalid="true"]')?.focus()
    }
  }, [result])

  // Shows errors that we found ourselves, without sending anything.
  function showFieldErrors(fieldErrors) {
    setResult({ ...NOTHING_SENT, fieldErrors })
  }

  // Sends the form. The caller passes three functions:
  //   send()            starts the request and returns its Promise
  //   onSuccess(answer) runs after a success, and can return a message for the user
  //   onError(error)    runs after an error (optional)
  async function submit({ send, onSuccess, onError }) {
    // WHY we stop here if a request is still running: with two quick clicks, the backend would get
    // two correct requests and add or redeem the points twice.
    // WHY a ref and not result.sending: a change of state only becomes visible when React runs the
    // component again. The second click could come before that. A ref changes at once.
    if (isSending.current) {
      return
    }
    isSending.current = true
    // "..." copies all values of an object, like {**NOTHING_SENT, "sending": True} in Python.
    setResult({ ...NOTHING_SENT, sending: true })

    // WHY there is no AbortController here, unlike when we load data: cancelling only means that we
    // stop listening. The backend may already have saved the points, and we would never know. So a
    // POST always runs to its end, even if the user leaves the page.
    try {
      const answer = await send()
      // If the user has left the page, we leave them alone. For example, a slow "Add customer" must
      // not suddenly open another page.
      if (isOnPage.current) {
        const success = onSuccess(answer) ?? null
        setResult({ ...NOTHING_SENT, success })
      }
    } catch (error) {
      if (isOnPage.current) {
        setResult(resultForError(error))
        // "?.()" calls the function only if there is one.
        onError?.(error)
      }
    } finally {
      isSending.current = false
    }
  }

  return { ...result, formRef, submit, showFieldErrors }
}

// Turns an error into what the form shows.
function resultForError(error) {
  // Only a status of 400 or higher tells us for sure that the backend refused.
  // WHY this is different from a failed GET: a GET only reads, so trying again is always safe. Here
  // the connection may have broken after the backend saved the points, but before its answer reached
  // us. If the user simply tried again, the points could be added twice.
  if (!(error.status >= 400)) {
    return { ...NOTHING_SENT, error: UNCLEAR_MESSAGE }
  }

  if (error.fieldErrors.length === 0) {
    return { ...NOTHING_SENT, error: error.message }
  }

  // From a list [{ field: 'points', message: '...' }] to an object { points: '...' }, so that each
  // field finds its own text. A field can have two errors. Then we show both.
  const fieldErrors = {}
  for (const { field, message } of error.fieldErrors) {
    // "null" is a word for programmers. For the user, the field is simply empty.
    const text = message === 'must not be null' ? 'must not be blank' : message
    fieldErrors[field] = fieldErrors[field] ? `${fieldErrors[field]}, ${text}` : text
  }
  return { ...NOTHING_SENT, fieldErrors }
}
