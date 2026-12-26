import { useState } from 'react'
import { createCustomer } from '../api.js'
import { useApiForm } from '../useApiForm.js'
import FormField from './FormField.jsx'

// The form to add a customer. It works like PointsForm.jsx, which explains the details.
export default function NewCustomerForm() {
  const [name, setName] = useState('')
  const [email, setEmail] = useState('')
  const form = useApiForm()

  function handleSubmit(event) {
    // Stay on the page and send the data with fetch, see PointsForm.jsx.
    event.preventDefault()

    form.submit({
      send: () => createCustomer({ name, email }),
      // Changing the address opens the page of the new customer, see useHashRoute.js.
      // WHY no success message: the new page itself shows that it worked.
      onSuccess: (customer) => {
        window.location.hash = `#/customers/${customer.id}`
      },
    })
  }

  return (
    <form className="form" ref={form.formRef} onSubmit={handleSubmit} noValidate>
      <h3>Add a customer</h3>

      <div className="fields">
        {/* WHY autoComplete is off: the browser would suggest the user's own name and email. */}
        <FormField
          label="Name"
          value={name}
          onChange={setName}
          error={form.fieldErrors.name}
          autoComplete="off"
          readOnly={form.sending}
        />
        {/* type="email" shows a keyboard with an @ on a phone. The backend checks the address. */}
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
