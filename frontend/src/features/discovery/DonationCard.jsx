import { Link } from 'react-router-dom'
import { AlertTriangle, ArrowRight, CalendarClock, MapPin, Snowflake } from 'lucide-react'
import { Badge, Card, ProgressBar, buttonStyles } from '../../components/ui'
import { useAuth } from '../../lib/auth.jsx'
import { allergenText, fmtDateTime, fmtQty } from '../../lib/format.js'
import ExpiryChip from '../../components/food/ExpiryChip.jsx'
import FoodImage from '../../components/food/FoodImage.jsx'

export default function DonationCard({ d }) {
  const { user } = useAuth()
  return (
    <Card padded={false} interactive className="group flex flex-col overflow-hidden">
      <Link to={`/donations/${d.id}`} className="relative block h-44 overflow-hidden" aria-label={`View ${d.foodName}`}>
        <div className="h-full w-full transition-transform duration-300 group-hover:scale-105"><FoodImage category={d.categoryName} /></div>
        <span className="absolute left-3 top-3"><Badge tone="neutral" className="bg-surface/90 backdrop-blur">{d.categoryName}</Badge></span>
        {d.matchScore != null && <span className="absolute right-3 top-3"><Badge tone="success" className="bg-surface/90 backdrop-blur">{Math.round(d.matchScore * 100)}% match</Badge></span>}
      </Link>
      <div className="flex flex-1 flex-col gap-3 p-5">
        <div>
          <Link to={`/donations/${d.id}`} className="line-clamp-1 text-base font-semibold text-ink hover:text-brand-700 dark:hover:text-brand-300">{d.foodName}</Link>
          <p className="mt-0.5 text-sm text-muted"><b className="font-semibold text-ink">{fmtQty(d.quantityAvailable)} {d.unit}</b> available of {fmtQty(d.quantityTotal)}</p>
        </div>
        <ProgressBar value={Number(d.quantityAvailable)} max={Number(d.quantityTotal)} label="Share still available" />
        <div className="flex flex-wrap gap-2"><ExpiryChip iso={d.expiryAt} />{d.distanceKm != null && <Badge tone="info"><MapPin className="h-3 w-3" aria-hidden="true" />{d.distanceKm} km</Badge>}</div>
        <ul className="space-y-1.5 text-sm text-muted">
          <li className="flex gap-2"><MapPin className="mt-0.5 h-4 w-4 shrink-0" aria-hidden="true" /><span className="line-clamp-1">{d.pickupAddress}</span></li>
          <li className="flex gap-2"><CalendarClock className="mt-0.5 h-4 w-4 shrink-0" aria-hidden="true" /><span>Pickup {fmtDateTime(d.pickupFrom)} – {fmtDateTime(d.pickupTo)}</span></li>
          {allergenText(d) && <li className="flex gap-2 text-amber-700 dark:text-amber-300"><AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" aria-hidden="true" /><span className="line-clamp-1">{allergenText(d)}</span></li>}
          {d.storageConditions && <li className="flex gap-2"><Snowflake className="mt-0.5 h-4 w-4 shrink-0" aria-hidden="true" /><span className="line-clamp-1">{d.storageConditions}</span></li>}
        </ul>
        <div className="mt-auto flex gap-2 pt-2">
          <Link to={`/donations/${d.id}`} className={buttonStyles({ variant: 'secondary', className: 'flex-1' })}>Details</Link>
          {user?.role === 'RECIPIENT' && <Link to={`/donations/${d.id}/request`} className={buttonStyles({ className: 'flex-1' })}>Request<ArrowRight className="h-4 w-4" /></Link>}
        </div>
      </div>
    </Card>
  )
}
