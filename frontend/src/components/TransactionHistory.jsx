import { useCallback, useRef } from 'react'
import { getTransactions } from '../api.js'
import { formatDateTime, formatNumber, formatSignedPoints } from '../format.js'
import { useApiData } from '../useApiData.js'

// "request" is an object such as { page: 0 }, and onRequest asks for another page.
export default function TransactionHistory({ customerId, request, onRequest }) {
  // Depends on the whole request and not only on the page, so that asking for the same page again
  // reloads it.
  const load = useCallback(
    (signal) => getTransactions(customerId, request.page, signal),
    [customerId, request],
  )
  const result = useApiData(load, { keepOld: true })
  const headingRef = useRef(null)

  function retry() {
    // The button is about to disappear, and the focus would be lost with it.
    headingRef.current.focus()
    onRequest({ page: request.page })
  }

  // With old rows on the page, an error can occur in the state 'loaded' too.
  const error = result.state === 'error' || result.outdated ? result.error : null

  return (
    <section className="history">
      <h3 ref={headingRef} tabIndex={-1}>
        Points history
      </h3>

      {result.state === 'loading' && (
        <p className="message" role="status">
          Loading points history...
        </p>
      )}

      {result.state === 'loaded' && result.data.totalElements === 0 && (
        <p className="message">No points activity yet.</p>
      )}

      {result.state === 'loaded' && result.data.totalElements > 0 && (
        <>
          <TransactionTable transactions={result.data.content} busy={result.refreshing} />
          <Pager
            data={result.data}
            // Count from the page that is loading, so that a second quick click on "Next" moves on.
            currentPage={result.refreshing ? request.page : result.data.page}
            onPage={(page) => onRequest({ page })}
          />
        </>
      )}

      {error && (
        <div className="message message-error" role="alert">
          <p>{error.message}</p>
          <button type="button" className="button" onClick={retry}>
            Try again
          </button>
        </div>
      )}
    </section>
  )
}

// CustomerList.jsx explains the roles.
function TransactionTable({ transactions, busy }) {
  return (
    <div
      className="table-area"
      role="region"
      aria-labelledby="history-caption"
      aria-busy={busy}
      tabIndex={0}
    >
      <table className="table transactions" role="table">
        <caption id="history-caption">Points earned and redeemed, newest first</caption>
        <thead role="rowgroup">
          <tr role="row">
            <th scope="col" role="columnheader">
              Date
            </th>
            <th scope="col" role="columnheader">
              Type
            </th>
            <th scope="col" role="columnheader">
              Description
            </th>
            <th scope="col" role="columnheader" className="number">
              Points
            </th>
          </tr>
        </thead>
        <tbody role="rowgroup">
          {transactions.map((transaction) => {
            // A word and a sign, because the colour alone would not be accessible.
            const redeemed = transaction.type === 'REDEEM'
            return (
              <tr key={transaction.id} role="row">
                <td role="cell" className="date">
                  <time dateTime={transaction.createdAt}>
                    {formatDateTime(transaction.createdAt)}
                  </time>
                </td>
                <td role="cell" className="type">
                  {redeemed ? 'Redeemed' : 'Earned'}
                </td>
                <td role="cell" className="description">
                  {transaction.description}
                </td>
                <td role="cell" className="number">
                  {formatSignedPoints(redeemed ? -transaction.points : transaction.points)}
                </td>
              </tr>
            )
          })}
        </tbody>
      </table>
    </div>
  )
}

function Pager({ data, currentPage, onPage }) {
  const isFirst = currentPage <= 0
  const isLast = currentPage >= data.totalPages - 1
  const entries = data.totalElements === 1 ? 'entry' : 'entries'

  return (
    <div className="pager">
      {/* aria-disabled and not disabled, because a disabled button loses the focus on the last
          page. */}
      <button
        type="button"
        className="button"
        aria-disabled={isFirst}
        onClick={() => !isFirst && onPage(currentPage - 1)}
      >
        Previous
      </button>
      {/* Uses the page of the data and not of the request, so that it always matches the rows
          above. */}
      <p role="status">
        Page {data.page + 1} of {formatNumber(data.totalPages)}
        <span className="total">
          {' '}
          ({formatNumber(data.totalElements)} {entries})
        </span>
      </p>
      <button
        type="button"
        className="button"
        aria-disabled={isLast}
        onClick={() => !isLast && onPage(currentPage + 1)}
      >
        Next
      </button>
    </div>
  )
}
