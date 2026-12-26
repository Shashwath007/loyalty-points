import { useCallback, useState } from 'react'
import { getCustomer } from '../api.js'
import { formatDate, formatNumber } from '../format.js'
import { useApiData } from '../useApiData.js'
import PointsForm from './PointsForm.jsx'
import TierBadge from './TierBadge.jsx'
import TransactionHistory from './TransactionHistory.jsx'

// A 4xx stays the same however often it is repeated, so only offer "Try again" for other errors.
function canTryAgain(error) {
  return error.status === null || error.status >= 500
}

export default function CustomerDetail({ id, onHeading, onRetry }) {
  const load = useCallback((signal) => getCustomer(id, signal), [id])
  const result = useApiData(load)

  // Lives here, because the form has to reset it too. It is not in the address, so the Back button
  // leaves the customer instead of turning pages.
  const [historyRequest, setHistoryRequest] = useState({ page: 0 })

  // Runs after points have changed, and after a 409.
  function handleChanged() {
    result.reload()
    // The newest entry is on the first page. A new object reloads the history even if that page is
    // already shown.
    setHistoryRequest({ page: 0 })
  }

  const heading = result.state === 'loaded' ? result.data.name : 'Customer'

  return (
    <>
      <p className="back">
        <a href="#/">Back to all customers</a>
      </p>

      {/* The key creates a new heading when the name arrives, so that onHeading runs again. */}
      <h2 key={heading} ref={onHeading} tabIndex={-1} className="page-heading">
        {heading}
      </h2>

      {result.state === 'loading' && (
        <p className="message" role="status">
          Loading customer...
        </p>
      )}

      {result.state === 'error' && (
        <div className="message message-error" role="alert">
          <p>{result.error.message}</p>
          {canTryAgain(result.error) && (
            <button type="button" className="button" onClick={onRetry}>
              Try again
            </button>
          )}
        </div>
      )}

      {result.state === 'loaded' && (
        <>
          <CustomerFacts customer={result.data} />
          {/* The numbers are still shown, but reloading them failed. */}
          {result.outdated && (
            <p className="message message-error" role="alert">
              These numbers may be out of date, because they could not be loaded again. Please reload
              the page.
            </p>
          )}
          <PointsForm customer={result.data} onChanged={handleChanged} />
          <TransactionHistory
            customerId={result.data.id}
            request={historyRequest}
            onRequest={setHistoryRequest}
          />
        </>
      )}
    </>
  )
}

function CustomerFacts({ customer }) {
  return (
    <dl className="facts">
      <div>
        <dt>Balance</dt>
        <dd className="balance">{formatNumber(customer.balance)}</dd>
      </div>
      <div>
        <dt>Tier</dt>
        <dd>
          <TierBadge tier={customer.tier} />
        </dd>
      </div>
      <div>
        <dt>Lifetime points</dt>
        <dd>{formatNumber(customer.lifetimePoints)}</dd>
        <dd className="note">
          They decide the tier and do not go down when points are redeemed.
        </dd>
      </div>
      <div>
        <dt>Email</dt>
        <dd>{customer.email}</dd>
      </div>
      <div>
        <dt>Customer since</dt>
        <dd>
          <time dateTime={customer.createdAt}>{formatDate(customer.createdAt)}</time>
        </dd>
      </div>
    </dl>
  )
}
