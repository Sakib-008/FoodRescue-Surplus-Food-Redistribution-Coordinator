import { useMemo, useState } from 'react'
import { LocateFixed, PackageSearch, X } from 'lucide-react'
import { Alert, Button, CardSkeletons, Card, EmptyState, Field, Input, PageHeader, Pagination, SearchInput, Select, useToast } from '../../components/ui'
import { api } from '../../lib/api.js'
import { useAuth } from '../../lib/auth.jsx'
import { getBrowserLocation } from '../../lib/format.js'
import { useDebounced, useLoad } from '../../lib/hooks.js'
import DonationCard from './DonationCard.jsx'

export default function BrowsePage() {
  const { user } = useAuth()
  const toast = useToast()
  const categories = useLoad(() => api('/api/categories'))
  const [f, setF] = useState({ q: '', category: '', minQty: '', radiusKm: '' })
  const [location, setLocation] = useState(user?.lat != null && user?.lng != null ? { lat: user.lat, lng: user.lng } : null)
  const [page, setPage] = useState(0)
  const q = useDebounced(f.q)
  const set = (k) => (e) => { setPage(0); setF({ ...f, [k]: e.target.value }) }

  // lat/lng are sent whenever known so cards can show their distance; radiusKm (if chosen) filters
  const params = useMemo(() => ({
    q, category: f.category, minQty: f.minQty, radiusKm: location ? f.radiusKm : '', page, size: 9,
    ...(location ? { lat: location.lat, lng: location.lng } : {}),
  }), [q, f.category, f.minQty, f.radiusKm, location, page])
  const list = useLoad(() => api('/api/donations', { params }), [JSON.stringify(params)])

  const locate = async () => {
    try { setLocation(await getBrowserLocation()); toast.success('Using your current location') } catch (err) { toast.error(err.message) }
  }
  const active = f.q || f.category || f.minQty || f.radiusKm
  const total = list.data?.totalElements

  return (
    <div>
      <PageHeader title="Available food" description="Only unexpired donations with stock left are shown. Filter by what you need and how far you can travel." />
      <Card className="mb-6">
        <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-[2fr_1.3fr_1fr_1.3fr_auto]">
          <Field label="Search"><SearchInput placeholder="Rice, bread, curry…" value={f.q} onChange={set('q')} /></Field>
          <Field label="Category">
            <Select value={f.category} onChange={set('category')}><option value="">All categories</option>{(categories.data || []).map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}</Select>
          </Field>
          <Field label="Min. quantity"><Input type="number" min="0" step="any" placeholder="Any" value={f.minQty} onChange={set('minQty')} /></Field>
          <Field label="Distance" hint={location ? undefined : 'Set your location to filter by distance'}>
            <Select value={f.radiusKm} onChange={set('radiusKm')} disabled={!location}><option value="">Any distance</option>{[2, 5, 10, 25, 50].map((k) => <option key={k} value={k}>Within {k} km</option>)}</Select>
          </Field>
          <div className="flex items-end gap-2">
            <Button variant="secondary" onClick={locate} title="Use my current location"><LocateFixed className="h-4 w-4" />{location ? 'Update' : 'Near me'}</Button>
            {active && <Button variant="ghost" onClick={() => { setPage(0); setF({ q: '', category: '', minQty: '', radiusKm: '' }) }}><X className="h-4 w-4" />Clear</Button>}
          </div>
        </div>
      </Card>

      {list.error && <Alert>{list.error}</Alert>}
      {!list.error && total !== undefined && <p className="mb-4 text-sm text-muted"><b className="text-ink">{total}</b> donation{total === 1 ? '' : 's'} found</p>}
      {list.loading ? <CardSkeletons count={6} /> : list.data && (
        list.data.content.length === 0
          ? <EmptyState icon={PackageSearch} title="No matching donations" description="Try widening the distance, clearing a filter, or check back soon - new food is posted every day." />
          : <>
            <div className="grid gap-5 sm:grid-cols-2 xl:grid-cols-3">{list.data.content.map((d) => <DonationCard key={d.id} d={d} />)}</div>
            <Pagination page={list.data.page} totalPages={list.data.totalPages} onChange={setPage} />
          </>
      )}
    </div>
  )
}
