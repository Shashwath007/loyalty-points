import { useEffect, useRef, useState } from 'react'

const NOTHING_SENT = { sending: false, fieldErrors: {}, error: null, success: null }

const UNCLEAR_MESSAGE =
  'The API did not answer, so it is not clear whether this was saved. ' +
  'Please reload the page and check before you try again.'

// Shared by all forms: sending, field errors, a general error and a success message.
export function useApiForm() {
  const [result, setResult] = useState(NOTHING_SENT)

  const formRef = useRef(null)
  const isSending = useRef(false)
  const isOnPage = useRef(false)

  useEffect(() => {
    isOnPage.current = true
    return () => {
      isOnPage.current = false
    }
  }, [])

  // Focus the first invalid field. This is an effect, because aria-invalid is only set after
  // rendering.
  useEffect(() => {
    if (Object.keys(result.fieldErrors).length > 0) {
      formRef.current?.querySelector('[aria-invalid="true"]')?.focus()
    }
  }, [result])

  // Shows errors that were found without sending anything.
  function showFieldErrors(fieldErrors) {
    setResult({ ...NOTHING_SENT, fieldErrors })
  }

  // send() returns the promise of the request. onSuccess(answer) can return a message for the user.
  // onError(error) is optional.
  async function submit({ send, onSuccess, onError }) {
    // Ignore a second click, because it would book the points twice. A ref changes at once, but
    // state only after the next render.
    if (isSending.current) {
      return
    }
    isSending.current = true
    setResult({ ...NOTHING_SENT, sending: true })

    // A POST is never cancelled: the backend may already have saved the change, and nobody would
    // know.
    try {
      const answer = await send()
      // The user may have left the page. A slow answer must not open another one.
      if (isOnPage.current) {
        const success = onSuccess(answer) ?? null
        setResult({ ...NOTHING_SENT, success })
      }
    } catch (error) {
      if (isOnPage.current) {
        setResult(resultForError(error))
        onError?.(error)
      }
    } finally {
      isSending.current = false
    }
  }

  return { ...result, formRef, submit, showFieldErrors }
}

function resultForError(error) {
  // Without a status of 400 or higher, the change may have been saved and only the answer lost. So
  // the form neither repeats the POST nor says that it failed.
  if (!(error.status >= 400)) {
    return { ...NOTHING_SENT, error: UNCLEAR_MESSAGE }
  }

  if (error.fieldErrors.length === 0) {
    return { ...NOTHING_SENT, error: error.message }
  }

  // A field can have several errors, so join them.
  const fieldErrors = {}
  for (const { field, message } of error.fieldErrors) {
    // More helpful for a user than "null".
    const text = message === 'must not be null' ? 'must not be blank' : message
    fieldErrors[field] = fieldErrors[field] ? `${fieldErrors[field]}, ${text}` : text
  }
  return { ...NOTHING_SENT, fieldErrors }
}
