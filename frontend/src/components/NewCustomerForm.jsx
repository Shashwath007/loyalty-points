import { useState } from 'react'
import { createCustomer } from '../api.js'
import { useApiForm } from '../useApiForm.js'
import FormField from './FormField.jsx'

export default function NewCustomerForm() {
  const [name, setName] = useState('')
  const [email, setEmail] = useState('')
  const form = useApiForm()

  function handleSubmit(event) {
    event.preventDefault()

    form.submit({
      send: () => createCustomer({ name, email }),
      // Opens the page of the new customer, which also shows that it worked.
      onSuccess: (customer) => {
        window.location.hash = `#/customers/${customer.id}`
      },
    })
  }

  return (
    <form className="form" ref={form.formRef} onSubmit={handleSubmit} noValidate>
      <h3>Add a customer</h3>

      <div className="fields">
        {/* Without this, the browser would suggest the user's own name and email. */}
        <FormField
          label="Name"
          value={name}
          onChange={setName}
          error={form.fieldErrors.name}
          autoComplete="off"
          readOnly={form.sending}
        />
        <FormField
          label="Email"
          type="email"
          value={email}
          onChange={setEmail}
          error={form.fieldErrors.email}
          autoComplete="off"
          readOnly={form.sending}
        />
      </div>

      <div role="alert">
        {form.error && <p className="form-message form-message-error">{form.error}</p>}
      </div>

      <button type="submit" className="button" aria-disabled={form.sending}>
        {form.sending ? 'Saving...' : 'Add customer'}
      </button>
    </form>
  )
}
