import { Link, useParams } from 'react-router-dom'
import { AlertTriangle, ArrowLeft, ArrowRight, CalendarClock, MapPin, Snowflake, UtensilsCrossed } from 'lucide-react'
import { Alert, Card, EmptyState, ListSkeleton, ProgressBar, SectionTitle, StatusBadge, buttonStyles } from '../../components/ui'
import { api } from '../../lib/api.js'
import { useAuth } from '../../lib/auth.jsx'
import { allergenText, fmtDateTime, fmtQty } from '../../lib/format.js'
import { useLoad } from '../../lib/hooks.js'
import ExpiryChip from '../../components/food/ExpiryChip.jsx'
import FoodImage from '../../components/food/FoodImage.jsx'

export default function DonationDetailPage() {
  const { id } = useParams()
  const { user } = useAuth()
  const { data: d, loading, error } = useLoad(() => api(`/api/donations/${id}`), [id])

  if (loading) return <ListSkeleton rows={3} />
  if (error) return <EmptyState icon={UtensilsCrossed} title="Donation not found" description={error} action={<Link to="/browse" className={buttonStyles({})}>Browse food</Link>} />

  const requestable = d.status === 'AVAILABLE' && user.role === 'RECIPIENT'
  return (
    <div>
      <Link to="/browse" className="mb-5 inline-flex items-center gap-1.5 text-sm font-medium text-muted hover:text-ink"><ArrowLeft className="h-4 w-4" />Back to browse</Link>
      <div className="grid gap-8 lg:grid-cols-[1.5fr_1fr]">
        <div className="space-y-6">
          <div className="overflow-hidden rounded-2xl border border-line">
            <div className="aspect-[16/9]"><FoodImage category={d.categoryName} alt={d.foodName} /></div>
          </div>
          <div>
            <div className="flex flex-wrap items-center gap-3"><h1 className="text-3xl font-bold tracking-tight text-ink">{d.foodName}</h1><StatusBadge status={d.status} /></div>
            <p className="mt-1 text-muted">{d.categoryName}</p>
            {d.description && <p className="mt-4 max-w-prose text-ink">{d.description}</p>}
          </div>
          <Card>
            <SectionTitle title="Food safety information" description="Please read before requesting." />
            <dl className="grid gap-4 sm:grid-cols-2">
              <div className="flex gap-3"><Snowflake className="mt-0.5 h-5 w-5 text-sky-500" aria-hidden="true" /><div><dt className="text-sm font-medium text-ink">Storage</dt><dd className="text-sm text-muted">{d.storageConditions || 'Not specified'}</dd></div></div>
              <div className="flex gap-3"><AlertTriangle className="mt-0.5 h-5 w-5 text-amber-500" aria-hidden="true" /><div><dt className="text-sm font-medium text-ink">Allergens</dt><dd className="text-sm text-muted">{allergenText(d) || 'None declared'}</dd></div></div>
            </dl>
          </Card>
        </div>

        <aside className="lg:sticky lg:top-24 lg:self-start">
          <Card className="space-y-5">
            <div>
              <p className="text-sm text-muted">Available now</p>
              <p className="text-3xl font-bold text-ink">{fmtQty(d.quantityAvailable)} <span className="text-lg font-medium text-muted">{d.unit}</span></p>
              <ProgressBar className="mt-3" value={Number(d.quantityAvailable)} max={Number(d.quantityTotal)} label="Share still available" />
              <p className="mt-1.5 text-xs text-muted">of {fmtQty(d.quantityTotal)} {d.unit} originally offered</p>
            </div>
            <ExpiryChip iso={d.expiryAt} />
            <ul className="space-y-3 text-sm">
              <li className="flex gap-3"><MapPin className="mt-0.5 h-4 w-4 shrink-0 text-muted" aria-hidden="true" /><span className="text-ink">{d.pickupAddress}</span></li>
              <li className="flex gap-3"><CalendarClock className="mt-0.5 h-4 w-4 shrink-0 text-muted" aria-hidden="true" /><span className="text-ink">Collect between<br />{fmtDateTime(d.pickupFrom)} and {fmtDateTime(d.pickupTo)}</span></li>
            </ul>
            {requestable
              ? <Link to={`/donations/${d.id}/request`} className={buttonStyles({ size: 'lg', className: 'w-full' })}>Request this food<ArrowRight className="h-4 w-4" /></Link>
              : user.role === 'RECIPIENT' ? <Alert>This donation is {d.status.toLowerCase()} and can no longer be requested.</Alert>
                : <p className="rounded-lg bg-subtle p-3 text-sm text-muted">Only recipients can request food.</p>}
          </Card>
        </aside>
      </div>
    </div>
  )
}
