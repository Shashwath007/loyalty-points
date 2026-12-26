import { useCallback, useState } from 'react'
import { getCustomer } from '../api.js'
import { formatDate, formatNumber } from '../format.js'
import { useApiData } from '../useApiData.js'
import PointsForm from './PointsForm.jsx'
import TierBadge from './TierBadge.jsx'
import TransactionHistory from './TransactionHistory.jsx'

// Trying again only helps if the problem can go away by itself: there was no answer (status null),
// or the server had a problem (500 or higher). A 400 or 404 means that the address is wrong, and
// asking the same question again gives the same answer.
function canTryAgain(error) {
  return error.status === null || error.status >= 500
}

// The page of one customer. onHeading and onRetry come from App, which explains them.
export default function CustomerDetail({ id, onHeading, onRetry }) {
  // useApiData loads again when it gets a different function. But a function that is written inside a
  // component is a new one each time the component runs, so it would load forever.
  // useCallback keeps the same function until something in the list at the end, here the id, changes.
  const load = useCallback((signal) => getCustomer(id, signal), [id])
  const result = useApiData(load)

  // Which page of the points history we want. The backend counts from 0.
  // WHY it lives here and not in the history: the form must be able to change it too. This is
  // "lifting state up" again, see App.jsx.
  // WHY it is in state and not in the address: it is a small detail of this page. Nobody shares a
  // link to "page 3 of the history", and the Back button should leave the customer, not turn pages.
  // For another customer, App makes a new CustomerDetail, so the history starts at the first page.
  const [historyRequest, setHistoryRequest] = useState({ page: 0 })

  // The form calls this after points were earned or redeemed, and after a 409.
  function handleChanged() {
    result.reload()
    // The newest entry is at the top of the first page, so we go there. This is a new object, so the
    // history loads again even if it already shows the first page.
    setHistoryRequest({ page: 0 })
  }

  // We only know the name after loading. Until then, and for an error, the heading is "Customer".
  const heading = result.state === 'loaded' ? result.data.name : 'Customer'

  return (
    <>
      {/* Outside of all conditions, so the way back is there in every state. */}
      <p className="back">
        <a href="#/">Back to all customers</a>
      </p>

      {/*
        tabIndex={-1} means: our code may move the focus here, but the Tab key skips it.
        WHY the key: when the name replaces "Customer", React makes a new heading and tells App about
        it. A screen reader then reads the name too.
      */}
      <h2 key={heading} ref={onHeading} tabIndex={-1} className="page-heading">
        {heading}
      </h2>

      {/* "a && b" shows b only if a is true. */}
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
          {/* The old numbers are still here, because loading the new ones failed. */}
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

// A small component that only this file uses. WHY: the function above stays short enough to read.
function CustomerFacts({ customer }) {
  return (
    // <dl> is a list of names (dt) and values (dd), like the items of a dict in Python.
    // WHY not only <div>: a screen reader can then say which value belongs to which name.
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
