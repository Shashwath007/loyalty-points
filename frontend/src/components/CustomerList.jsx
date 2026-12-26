import { useEffect, useState } from 'react'
import { getCustomers, SWAGGER_URL } from '../api.js'
import { formatDate, formatNumber } from '../format.js'
import TierBadge from './TierBadge.jsx'

// Loads the customers and shows them.
//
// Props are the values that a parent gives to a component, like the arguments of a function in
// Python. App writes <CustomerList onRetry={retry} />, and React calls CustomerList({ onRetry }).
// The curly braces take the value out of the props object. Props are read-only for the component.
// onRetry is a function. By calling it, the list can tell App that the user wants to try again.
export default function CustomerList({ onRetry }) {
  // WHY one object and not three separate values: "loading", "error" and "loaded" can never be true
  // at the same time, and this way we cannot mix them up by mistake.
  const [result, setResult] = useState({ state: 'loading' })

  // Load the customers once, when the list appears. App.jsx explains effects and cancelling.
  useEffect(() => {
    const controller = new AbortController()

    getCustomers(controller.signal)
      .then((customers) => setResult({ state: 'loaded', customers }))
      .catch((error) => {
        // We cancelled the request ourselves, so there is nothing to show.
        if (!controller.signal.aborted) {
          setResult({ state: 'error', message: error.message })
        }
      })

    return () => controller.abort()
  }, [])

  // From here on, each state has its own return, like a chain of "if ...: return ..." in Python.
  if (result.state === 'loading') {
    return (
      <p className="message" role="status">
        Loading customers...
      </p>
    )
  }

  if (result.state === 'error') {
    return (
      // role="alert" makes screen readers say the message at once.
      <div className="message message-error" role="alert">
        <p>{result.message}</p>
        {/* onRetry without brackets: we hand over the function. onRetry() would call it right now. */}
        <button type="button" className="button" onClick={onRetry}>
          Try again
        </button>
      </div>
    )
  }

  if (result.customers.length === 0) {
    return (
      <div className="message">
        <p>No customers yet.</p>
        <p>
          You can create one on the <a href={SWAGGER_URL}>Swagger page</a>. Then reload this page.
        </p>
      </div>
    )
  }

  return (
    // Only this area scrolls sideways if the table is too wide.
    // tabIndex makes it reachable with the Tab key. WHY: people who use only a keyboard can then
    // scroll it with the arrow keys. Screen readers use the caption as its name.
    <div className="table-area" role="region" aria-labelledby="customers-caption" tabIndex={0}>
      <table className="table">
        <caption id="customers-caption">Customers</caption>
        <thead>
          <tr>
            {/* scope tells screen readers which cells a heading belongs to. */}
            <th scope="col">Name</th>
            <th scope="col">Email</th>
            <th scope="col">Tier</th>
            <th scope="col" className="number">
              Balance
            </th>
            <th scope="col">Customer since</th>
          </tr>
        </thead>
        <tbody>
          {/*
            .map() makes a new list by calling a function for every item. In Python, this would be
            [row(customer) for customer in customers].

            WHY each row needs a key: when the list changes, React compares the old rows with the
            new ones. The key tells it which row is which customer, like a primary key in a
            database. Without it, React can only go by the position, and after a row is added at the
            top, it would mix the rows up. So we use the id, and never the position in the list.

            WHY the name is safe: React always shows values in curly braces as plain text. If
            somebody registers with HTML in their name, it is shown and never run. Jinja calls this
            autoescaping.
          */}
          {result.customers.map((customer) => (
            <tr key={customer.id}>
              <th scope="row">{customer.name}</th>
              <td>{customer.email}</td>
              <td>
                <TierBadge tier={customer.tier} />
              </td>
              <td className="number">{formatNumber(customer.balance)}</td>
              <td className="date">
                {/* People see the short date, and programs can read the exact time. */}
                <time dateTime={customer.createdAt}>{formatDate(customer.createdAt)}</time>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
