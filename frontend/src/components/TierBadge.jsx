// The backend sends the tier in capitals, because it is an enum in Java. People see a normal word.
const TIER_NAMES = {
  SILVER: 'Silver',
  GOLD: 'Gold',
  PLATINUM: 'Platinum',
}

// Shows a tier as a small coloured label.
// WHY the name is always there: some people cannot tell the colours apart, and a screen reader
// cannot see them at all.
//
// The part in the brackets, { tier }, is explained in CustomerList.jsx ("props").
export default function TierBadge({ tier }) {
  return (
    // If the backend gets a new tier one day, "?? tier" shows its raw name instead of nothing.
    <span className={`tier tier-${tier.toLowerCase()}`}>{TIER_NAMES[tier] ?? tier}</span>
  )
}
