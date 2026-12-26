import { useId } from 'react'

// One field of a form: a label, an input and, if something is wrong, the error text below it.
//
// This is a "controlled" input: the text lives in the state of the form, and the input only shows it.
// On every key press, the browser calls onChange, the form saves the new text in its state, and React
// shows it. WHY this detour: the form always knows what was typed, and it can clear the field by
// changing its state. Without onChange, typing would have no effect.
//
// "...inputProps" collects all other props, like **kwargs in Python, and hands them to the input.
export default function FormField({ label, value, onChange, error, ...inputProps }) {
  // Creates ids that no other field on the page has. The label and the error text need them.
  const id = useId()
  const errorId = `${id}-error`

  return (
    <div className="field">
      {/* htmlFor connects the label with the input, so a click on the label selects the field. */}
      <label htmlFor={id}>{label}</label>
      {/*
        WHY the aria attributes: people see the red text below the field, but a screen reader only
        reads the field itself. aria-invalid says that the value is wrong, and aria-describedby says
        where the explanation is. With "undefined", React leaves an attribute out.
      */}
      <input
        id={id}
        value={value}
        onChange={(event) => onChange(event.target.value)}
        aria-invalid={error ? true : undefined}
        aria-describedby={error ? errorId : undefined}
        {...inputProps}
      />
      {error && (
        <p id={errorId} className="field-error">
          {error}
        </p>
      )}
    </div>
  )
}
