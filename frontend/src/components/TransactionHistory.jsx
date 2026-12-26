import { useCallback, useRef } from 'react'
import { getTransactions } from '../api.js'
import { formatDateTime, formatNumber, formatSignedPoints } from '../format.js'
import { useApiData } from '../useApiData.js'

// The points history of one customer, newest first and one page at a time.
//
// "request" is an object such as { page: 0 }. It says which page we want, and "onRequest" asks for
// another one. Both live in CustomerDetail.jsx, which explains why.
export default function TransactionHistory({ customerId, request, onRequest }) {
  // CustomerDetail.jsx explains useCallback.
  // WHY the whole request is in the list, and not only request.page: each new request is a new
  // object, even for the same page. So asking for page 0 again really loads it again.
  const load = useCallback(
    (signal) => getTransactions(customerId, request.page, signal),
    [customerId, request],
  )
  // WHY keepOld: the old rows stay on the page until the new ones are there, so nothing jumps.
  const result = useApiData(load, { keepOld: true })
  const headingRef = useRef(null)

  // Asks for the page that failed once more.
  function retry() {
    // The button is about to go away. WHY we move the focus first: otherwise it would be lost, and
    // people who use a keyboard would have to start again at the top of the page.
    headingRef.current.focus()
    onRequest({ page: request.page })
  }

  // If there are old rows, "loaded" and an error can be true together: another page failed.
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
            // While another page loads, we count from the page that is on its way. WHY: a second
            // quick click on "Next" then goes one page further, and not to the same page again.
            currentPage={result.refreshing ? request.page : result.data.page}
            onPage={(page) => onRequest({ page })}
          />
        </>
      )}

      {/* Only this part of the page shows the error. The balance and the form still work. */}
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

// CustomerList.jsx explains the parts of a table, the roles, .map() and the key.
// On a phone, no value needs a label here: the words, the sign and the date speak for themselves.
function TransactionTable({ transactions, busy }) {
  return (
    // aria-busy tells screen readers that these rows are about to be replaced.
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
            // The backend always sends a positive number, and the type says in which direction.
            // WHY a word and a sign, and no colours: everybody can read them.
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

// The buttons and the page number below the table.
function Pager({ data, currentPage, onPage }) {
  const isFirst = currentPage <= 0
  const isLast = currentPage >= data.totalPages - 1
  const entries = data.totalElements === 1 ? 'entry' : 'entries'

  return (
    <div className="pager">
      {/*
        WHY aria-disabled and not disabled: a disabled button loses the keyboard focus. Somebody who
        reaches the last page with "Next" would suddenly be nowhere. So the button stays, looks
        inactive, and a click does nothing.
      */}
      <button
        type="button"
        className="button"
        aria-disabled={isFirst}
        onClick={() => !isFirst && onPage(currentPage - 1)}
      >
        Previous
      </button>
      {/*
        WHY + 1: the backend counts pages from 0, like the items of a list in Python. People count
        from 1.
        WHY the number comes from the data and not from the request: it then always belongs to the
        rows above, even if the next page is still loading or has failed.
        role="status" makes screen readers say the new page number.
      */}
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
