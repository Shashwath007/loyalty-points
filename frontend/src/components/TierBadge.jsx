const TIER_NAMES = {
  SILVER: 'Silver',
  GOLD: 'Gold',
  PLATINUM: 'Platinum',
}

// Always shows the name, because the colour alone is not accessible.
export default function TierBadge({ tier }) {
  return (
    // Falls back to the raw name if the backend adds a tier.
    <span className={`tier tier-${tier.toLowerCase()}`}>{TIER_NAMES[tier] ?? tier}</span>
  )
}
