import { useMemo, useState } from 'react'
import { LocateFixed, Sparkles } from 'lucide-react'
import { Alert, Button, Card, CardSkeletons, EmptyState, PageHeader, Select, cx, useToast } from '../../components/ui'
import { api } from '../../lib/api.js'
import { useAuth } from '../../lib/auth.jsx'
import { getBrowserLocation } from '../../lib/format.js'
import { useLoad } from '../../lib/hooks.js'
import DonationCard from './DonationCard.jsx'

export default function RecommendedPage() {
  const { user } = useAuth()
  const toast = useToast()
  const categories = useLoad(() => api('/api/categories'))
  const [picked, setPicked] = useState([])
  const [radiusKm, setRadiusKm] = useState('25')
  const [location, setLocation] = useState(user?.lat != null && user?.lng != null ? { lat: user.lat, lng: user.lng } : null)

  const params = useMemo(() => ({ categories: picked.join(','), radiusKm, ...(location || {}) }), [picked, radiusKm, location])
  const list = useLoad(() => api('/api/donations/recommended', { params }), [JSON.stringify(params)])
  const toggle = (id) => setPicked((p) => (p.includes(id) ? p.filter((x) => x !== id) : [...p, id]))

  return (
    <div>
      <PageHeader title="Best matches for you" description="Ranked by your preferred categories, distance and how soon the food expires. Only pickups that are still feasible are listed." />
      <Card className="mb-6 space-y-5">
        <div>
          <p className="mb-2 text-sm font-medium text-ink">Categories I can use <span className="font-normal text-muted">(none selected = all)</span></p>
          <div className="flex flex-wrap gap-2" role="group" aria-label="Categories">
            {(categories.data || []).map((c) => (
              <button key={c.id} type="button" aria-pressed={picked.includes(c.id)} onClick={() => toggle(c.id)}
                className={cx('rounded-full border px-3.5 py-1.5 text-sm font-medium transition',
                  picked.includes(c.id) ? 'border-brand-600 bg-brand-600 text-white shadow-sm' : 'border-line bg-surface text-ink hover:bg-subtle')}>{c.name}</button>
            ))}
          </div>
        </div>
        <div className="flex flex-wrap items-end gap-4">
          <label className="text-sm font-medium text-ink">Maximum distance
            <Select className="mt-1.5 !w-44" value={radiusKm} onChange={(e) => setRadiusKm(e.target.value)}>{[5, 10, 25, 50, 100].map((k) => <option key={k} value={k}>{k} km</option>)}</Select>
          </label>
          <Button variant="secondary" onClick={async () => { try { setLocation(await getBrowserLocation()); toast.success('Location updated') } catch (err) { toast.error(err.message) } }}>
            <LocateFixed className="h-4 w-4" />Use my current location
          </Button>
          <p className="pb-2 text-sm text-muted">{location ? 'Distance is part of the ranking.' : 'No location set - distance is ignored in the ranking.'}</p>
        </div>
      </Card>

      {list.error && <Alert>{list.error}</Alert>}
      {list.loading ? <CardSkeletons count={3} /> : list.data && (
        list.data.length === 0
          ? <EmptyState icon={Sparkles} title="Nothing matches right now" description="Try more categories or a larger distance. New donations appear throughout the day." />
          : <div className="grid gap-5 sm:grid-cols-2 xl:grid-cols-3">{list.data.map((d) => <DonationCard key={d.id} d={d} />)}</div>
      )}
    </div>
  )
}
