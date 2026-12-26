// Small functions that turn values from the API into text that is pleasant to read.

// Intl is built into the browser and knows how people write numbers and dates in each country.
// "undefined" means: use the settings of the user's browser. WHY: 5500 is written 5,500 in India
// and 5.500 in Germany. Each user sees what they are used to.
// WHY up here and not inside the functions: creating these is slow compared to using them, and a
// table uses them many times.
const numberFormat = new Intl.NumberFormat(undefined)
const dateFormat = new Intl.DateTimeFormat(undefined, { dateStyle: 'medium' })
const dateTimeFormat = new Intl.DateTimeFormat(undefined, {
  dateStyle: 'medium',
  timeStyle: 'short',
})
// "exceptZero" also writes the plus sign, which people usually leave out.
const signedFormat = new Intl.NumberFormat(undefined, { signDisplay: 'exceptZero' })

// 5500 becomes "5,500".
export function formatNumber(value) {
  return numberFormat.format(value)
}

// "2026-12-26T20:30:00Z" becomes "27 Dec 2026" for a user in India.
// WHY the day can differ: the backend sends every time in UTC, which is what the Z at the end means.
// The browser converts it to the time zone of the user. 20:30 in UTC is already 02:00 the next day
// in India. The backend does not know where the user is, so the browser is the right place for this.
export function formatDate(isoText) {
  return dateFormat.format(new Date(isoText))
}

// The same with the time, for example "27 Dec 2026, 2:00 am".
export function formatDateTime(isoText) {
  return dateTimeFormat.format(new Date(isoText))
}

// 1200 becomes "+1,200" and -50 becomes "-50".
// WHY the plus sign: in a list of changes, it says at once that points were added.
export function formatSignedPoints(value) {
  return signedFormat.format(value)
}
