// undefined selects the locale of the user's browser. The formatters are created once, because
// creating them is slow.
const numberFormat = new Intl.NumberFormat(undefined)
const dateFormat = new Intl.DateTimeFormat(undefined, { dateStyle: 'medium' })
const dateTimeFormat = new Intl.DateTimeFormat(undefined, {
  dateStyle: 'medium',
  timeStyle: 'short',
})
const signedFormat = new Intl.NumberFormat(undefined, { signDisplay: 'exceptZero' })

export function formatNumber(value) {
  return numberFormat.format(value)
}

// The backend sends UTC and the browser converts it, so the day can differ from the one in the
// JSON.
export function formatDate(isoText) {
  return dateFormat.format(new Date(isoText))
}

export function formatDateTime(isoText) {
  return dateTimeFormat.format(new Date(isoText))
}

// 1200 becomes "+1,200".
export function formatSignedPoints(value) {
  return signedFormat.format(value)
}
