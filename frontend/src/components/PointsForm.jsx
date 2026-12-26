import { useState } from 'react'
import { earnPoints, redeemPoints } from '../api.js'
import { formatNumber } from '../format.js'
import { useApiForm } from '../useApiForm.js'
import FormField from './FormField.jsx'

// Returns a number, null for an empty field, or undefined if the text is not a whole number. This
// is the only check in the browser, because the backend owns the rules. It is needed here, because
// JavaScript would silently round very large numbers.
function parsePoints(text) {
  const trimmed = text.trim()
  if (trimmed === '') {
    return null
  }
  // A minus sign is allowed, because the backend explains the error.
  if (!/^-?\d+$/.test(trimmed)) {
    return undefined
  }
  const number = Number(trimmed)
  return Number.isSafeInteger(number) ? number : undefined
}

export default function PointsForm({ customer, onChanged }) {
  const [action, setAction] = useState('earn')
  const [points, setPoints] = useState('')
  const [description, setDescription] = useState('')
  const form = useApiForm()

  function handleSubmit(event) {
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
        // The balance on the page is out of date, for example after a redeem on another device.
        if (error.status === 409) {
          onChanged()
        }
      },
    })
  }

  return (
    // noValidate, because the browser would show its own messages instead of those of the backend.
    <form className="form" ref={form.formRef} onSubmit={handleSubmit} noValidate>
      <h3>Earn or redeem points</h3>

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
        {/* Not type="number": the browser would report "10.5.3" as empty. */}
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

      {/* Always rendered, because screen readers only announce changes in an element that
          already exists. */}
      <div role="alert">
        {form.error && <p className="form-message form-message-error">{form.error}</p>}
      </div>
      <div role="status">
        {form.success && <p className="form-message form-message-success">{form.success}</p>}
      </div>

      {/* aria-disabled and not disabled, because a disabled button loses the focus. useApiForm
          ignores the extra clicks. */}
      <button type="submit" className="button" aria-disabled={form.sending}>
        {form.sending ? 'Saving...' : action === 'earn' ? 'Earn points' : 'Redeem points'}
      </button>
    </form>
  )
}

function successMessage(action, number, oldTier, answer) {
  const word = number === 1 ? 'point' : 'points'
  const done = action === 'earn' ? 'added' : 'redeemed'
  const message = `${formatNumber(number)} ${word} ${done}. New balance: ${formatNumber(answer.balance)}.`
  if (answer.tier === oldTier) {
    return message
  }
  const tierName = answer.tier[0] + answer.tier.slice(1).toLowerCase()
  return `${message} New tier: ${tierName}.`
}
