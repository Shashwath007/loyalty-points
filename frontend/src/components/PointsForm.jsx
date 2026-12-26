import { useState } from 'react'
import { earnPoints, redeemPoints } from '../api.js'
import { formatNumber } from '../format.js'
import { useApiForm } from '../useApiForm.js'
import FormField from './FormField.jsx'

// Turns the typed text into what we send: a number, null for an empty field, or undefined if it is
// not a whole number.
//
// This is the only check in the browser. All rules, such as "greater than 0", are in the backend.
// WHY: rules that exist in two places will differ one day. The backend has to check them anyway,
// because anybody can call it without our page.
// WHY this one check is here: the number has to survive the way to the backend. JavaScript only
// stores whole numbers exactly up to about 9 quadrillion. Above that, it would silently send a
// different number than the user typed.
function parsePoints(text) {
  const trimmed = text.trim()
  if (trimmed === '') {
    return null
  }
  // An optional minus sign and then only digits. A minus is fine here: the backend explains it.
  if (!/^-?\d+$/.test(trimmed)) {
    return undefined
  }
  const number = Number(trimmed)
  return Number.isSafeInteger(number) ? number : undefined
}

// The form to earn or redeem points. onChanged tells the page to load the customer again.
export default function PointsForm({ customer, onChanged }) {
  const [action, setAction] = useState('earn')
  const [points, setPoints] = useState('')
  const [description, setDescription] = useState('')
  const form = useApiForm()

  function handleSubmit(event) {
    // By default, the browser itself sends a form and loads a new page, as in a classic Django app.
    // preventDefault stops that, because we send the data with fetch and stay on the page.
    event.preventDefault()

    const number = parsePoints(points)
    if (number === undefined) {
      form.showFieldErrors({ points: 'must be a whole number' })
      return
    }

    const sendPoints = action === 'earn' ? earnPoints : redeemPoints
    form.submit({
      send: () => sendPoints(customer.id, { points: number, description }),
      onSuccess: (answer) => {
        setPoints('')
        setDescription('')
        onChanged()
        return successMessage(action, number, customer.tier, answer)
      },
      onError: (error) => {
        // A 409 means that the backend knows something that this page does not. Perhaps somebody
        // else redeemed points in the meantime. So we load the real numbers.
        // We do not touch the fields, so everything the user typed is still there.
        if (error.status === 409) {
          onChanged()
        }
      },
    })
  }

  return (
    // noValidate switches off the checks of the browser. WHY: it would show its own messages, in its
    // own words, and the messages of our backend would never be seen.
    <form className="form" ref={form.formRef} onSubmit={handleSubmit} noValidate>
      <h3>Earn or redeem points</h3>

      {/* fieldset and legend connect the two choices with their question for screen readers. */}
      <fieldset className="choices">
        <legend>What would you like to do?</legend>
        <label>
          <input
            type="radio"
            name="action"
            checked={action === 'earn'}
            onChange={() => setAction('earn')}
          />
          Earn
        </label>
        <label>
          <input
            type="radio"
            name="action"
            checked={action === 'redeem'}
            onChange={() => setAction('redeem')}
          />
          Redeem
        </label>
      </fieldset>

      <div className="fields">
        {/*
          WHY not type="number": for a text such as "10.5.3", the browser would give us an empty
          value, and we could not tell it apart from an empty field.
          inputMode still shows the number keys on a phone.
        */}
        <FormField
          label="Points"
          value={points}
          onChange={setPoints}
          error={form.fieldErrors.points}
          inputMode="numeric"
          autoComplete="off"
          readOnly={form.sending}
        />
        <FormField
          label="Description"
          value={description}
          onChange={setDescription}
          error={form.fieldErrors.description}
          autoComplete="off"
          readOnly={form.sending}
        />
      </div>

      {/*
        WHY these two boxes are always there, even when empty: screen readers only notice a new text
        for sure if its box was on the page before.
      */}
      <div role="alert">
        {form.error && <p className="form-message form-message-error">{form.error}</p>}
      </div>
      <div role="status">
        {form.success && <p className="form-message form-message-success">{form.success}</p>}
      </div>

      {/*
        WHY aria-disabled and not disabled: a disabled button loses the keyboard focus. useApiForm
        already ignores a second click.
      */}
      <button type="submit" className="button" aria-disabled={form.sending}>
        {form.sending ? 'Saving...' : action === 'earn' ? 'Earn points' : 'Redeem points'}
      </button>
    </form>
  )
}

// For example "1,200 points added. New balance: 1,200. New tier: Gold."
function successMessage(action, number, oldTier, answer) {
  const word = number === 1 ? 'point' : 'points'
  const done = action === 'earn' ? 'added' : 'redeemed'
  const message = `${formatNumber(number)} ${word} ${done}. New balance: ${formatNumber(answer.balance)}.`
  if (answer.tier === oldTier) {
    return message
  }
  // The backend sends "GOLD". In a sentence, we write "Gold".
  const tierName = answer.tier[0] + answer.tier.slice(1).toLowerCase()
  return `${message} New tier: ${tierName}.`
}
