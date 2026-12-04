import { useMemo, useState } from 'react'
import { CalendarClock, Pencil, Plus, Package, XCircle } from 'lucide-react'
import { Alert, Button, Card, EmptyState, ListSkeleton, PageHeader, ProgressBar, StatCard, StatusBadge, Tabs, useConfirm, useToast } from '../../components/ui'
import { api } from '../../lib/api.js'
import { useAuth } from '../../lib/auth.jsx'
import { fmtDateTime, fmtQty } from '../../lib/format.js'
import { useLoad } from '../../lib/hooks.js'
import ExpiryChip from '../../components/food/ExpiryChip.jsx'
import FoodImage from '../../components/food/FoodImage.jsx'
import DonationFormDrawer from './DonationFormDrawer.jsx'

const GROUPS = {
  active: (d) => d.status === 'AVAILABLE' || d.status === 'RESERVED',
  completed: (d) => d.status === 'COMPLETED',
  closed: (d) => d.status === 'EXPIRED' || d.status === 'CANCELLED',
}

export default function MyDonationsPage() {
  const { user } = useAuth()
  const toast = useToast()
  const confirm = useConfirm()
  const donations = useLoad(() => api('/api/donations/mine'))
  const categories = useLoad(() => api('/api/categories'))
  const [editing, setEditing] = useState(null)       // null = closed, {} = new, donation = edit
  const [tab, setTab] = useState('active')

  const all = donations.data || []
  const counts = useMemo(() => ({ all: all.length, active: all.filter(GROUPS.active).length, completed: all.filter(GROUPS.completed).length, closed: all.filter(GROUPS.closed).length }), [all])
  const shown = tab === 'all' ? all : all.filter(GROUPS[tab])

  const cancel = async (d) => {
    const ok = await confirm({ title: 'Cancel this donation?', message: `"${d.foodName}" will no longer be visible to recipients. This cannot be undone.`, confirmLabel: 'Cancel donation', cancelLabel: 'Keep it', danger: true })
    if (!ok) return
    try { await api(`/api/donations/${d.id}`, { method: 'DELETE' }); toast.success('Donation cancelled'); donations.reload() } catch (err) { toast.error(err.message) }
  }

  return (
    <div>
      <PageHeader title="My donations" description="Publish surplus food and follow it from posting to delivery."
        actions={<Button onClick={() => setEditing({})}><Plus className="h-4 w-4" />New donation</Button>} />

      <div className="mb-6 grid gap-4 sm:grid-cols-3">
        <StatCard icon={Package} tone="brand" label="Active listings" value={counts.active} />
        <StatCard icon={CalendarClock} tone="sky" label="Delivered" value={counts.completed} />
        <StatCard icon={XCircle} tone="amber" label="Expired or cancelled" value={counts.closed} />
      </div>

      <Tabs value={tab} onChange={setTab} tabs={[
        { value: 'active', label: 'Active', count: counts.active }, { value: 'completed', label: 'Completed', count: counts.completed },
        { value: 'closed', label: 'Expired / cancelled', count: counts.closed }, { value: 'all', label: 'All', count: counts.all }]} />

      {donations.error && <Alert>{donations.error}</Alert>}
      {donations.loading ? <ListSkeleton /> : shown.length === 0 ? (
        <EmptyState icon={Package} title={tab === 'active' ? 'No active donations' : 'Nothing here'} description="Post the food you cannot use and volunteers will help it reach people who can."
          action={<Button onClick={() => setEditing({})}><Plus className="h-4 w-4" />Post a donation</Button>} />
      ) : (
        <ul className="space-y-4">
          {shown.map((d) => (
            <li key={d.id}>
              <Card padded={false} className="flex flex-col overflow-hidden sm:flex-row">
                <div className="h-40 sm:h-auto sm:w-48 sm:shrink-0"><FoodImage category={d.categoryName} /></div>
                <div className="flex flex-1 flex-col gap-3 p-5">
                  <div className="flex flex-wrap items-start justify-between gap-2">
                    <div><h2 className="text-lg font-semibold text-ink">{d.foodName}</h2><p className="text-sm text-muted">{d.categoryName}</p></div>
                    <StatusBadge status={d.status} />
                  </div>
                  <div>
                    <p className="mb-1.5 text-sm text-muted"><b className="text-ink">{fmtQty(d.quantityAvailable)}</b> of {fmtQty(d.quantityTotal)} {d.unit} still available</p>
                    <ProgressBar value={Number(d.quantityAvailable)} max={Number(d.quantityTotal)} label="Share still available" />
                  </div>
                  <div className="flex flex-wrap items-center gap-x-5 gap-y-2 text-sm text-muted">
                    {GROUPS.active(d) && <ExpiryChip iso={d.expiryAt} />}
                    <span className="flex items-center gap-1.5"><CalendarClock className="h-4 w-4" aria-hidden="true" />Pickup {fmtDateTime(d.pickupFrom)} – {fmtDateTime(d.pickupTo)}</span>
                  </div>
                  {(d.status === 'AVAILABLE' || d.status === 'RESERVED') && (
                    <div className="mt-auto flex gap-2 pt-1">
                      {d.status === 'AVAILABLE' && <Button variant="secondary" size="sm" onClick={() => setEditing(d)}><Pencil className="h-3.5 w-3.5" />Edit</Button>}
                      <Button variant="dangerSoft" size="sm" onClick={() => cancel(d)}><XCircle className="h-3.5 w-3.5" />Cancel donation</Button>
                    </div>
                  )}
                </div>
              </Card>
            </li>
          ))}
        </ul>
      )}

      {editing && categories.data && (
        <DonationFormDrawer key={editing.id || 'new'} open donation={editing.id ? editing : null} categories={categories.data} user={user}
          onClose={() => setEditing(null)} onSaved={() => { setEditing(null); donations.reload() }} />
      )}
    </div>
  )
}
