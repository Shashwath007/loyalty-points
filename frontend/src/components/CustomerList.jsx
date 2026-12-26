import { getCustomers } from '../api.js'
import { formatDate, formatNumber } from '../format.js'
import { useApiData } from '../useApiData.js'
import NewCustomerForm from './NewCustomerForm.jsx'
import TierBadge from './TierBadge.jsx'

export default function CustomerList({ onHeading, onRetry }) {
  return (
    <>
      <h2 ref={onHeading} tabIndex={-1} className="page-heading">
        Customers
      </h2>
      <NewCustomerForm />
      <CustomerTable onRetry={onRetry} />
    </>
  )
}

function CustomerTable({ onRetry }) {
  const result = useApiData(getCustomers)

  if (result.state === 'loading') {
    return (
      <p className="message" role="status">
        Loading customers...
      </p>
    )
  }

  if (result.state === 'error') {
    return (
      <div className="message message-error" role="alert">
        <p>{result.error.message}</p>
        <button type="button" className="button" onClick={onRetry}>
          Try again
        </button>
      </div>
    )
  }

  if (result.data.length === 0) {
    return <p className="message">No customers yet. Add the first one with the form above.</p>
  }

  return (
    // index.css turns the rows into blocks on a phone. Some browsers then no longer treat this as a
    // table, and the explicit roles keep it one for screen readers. tabIndex lets keyboard users
    // scroll it.
    <div className="table-area" role="region" aria-labelledby="customers-caption" tabIndex={0}>
      <table className="table customers" role="table">
        <caption id="customers-caption">All customers, oldest first</caption>
        <thead role="rowgroup">
          <tr role="row">
            <th scope="col" role="columnheader">
              Name
            </th>
            <th scope="col" role="columnheader">
              Email
            </th>
            <th scope="col" role="columnheader">
              Tier
            </th>
            <th scope="col" role="columnheader" className="number">
              Balance
            </th>
            <th scope="col" role="columnheader">
              Customer since
            </th>
          </tr>
        </thead>
        <tbody role="rowgroup">
          {result.data.map((customer) => (
            <tr key={customer.id} role="row">
              <th scope="row" role="rowheader" className="name">
                <a href={`#/customers/${customer.id}`}>{customer.name}</a>
              </th>
              <td role="cell" className="email">
                {customer.email}
              </td>
              <td role="cell" className="tier-cell">
                <TierBadge tier={customer.tier} />
              </td>
              <td role="cell" className="number">
                {/* Replaces the column heading on a phone. It is hidden from screen readers,
                    because they already read the heading. */}
                <span className="phone-label" aria-hidden="true">
                  Balance{' '}
                </span>
                {formatNumber(customer.balance)}
              </td>
              <td role="cell" className="date">
                <span className="phone-label" aria-hidden="true">
                  Customer since{' '}
                </span>
                <time dateTime={customer.createdAt}>{formatDate(customer.createdAt)}</time>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
