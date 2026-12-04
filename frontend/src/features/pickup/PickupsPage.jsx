import { useMemo, useState } from 'react'
import { CalendarClock, CheckCircle2, ExternalLink, MapPin, PackageCheck, Truck, Undo2 } from 'lucide-react'
import { Alert, Button, Card, EmptyState, ListSkeleton, PageHeader, Stepper, StatCard, StatusBadge, Tabs, useConfirm, useToast } from '../../components/ui'
import { api } from '../../lib/api.js'
import { fmtDateTime, fmtQty } from '../../lib/format.js'
import { useLoad } from '../../lib/hooks.js'

const STEPS = ['Assigned', 'Picked up', 'Delivered']
const STEP_INDEX = { ASSIGNED: 0, PICKED_UP: 1, DELIVERED: 2 }
const mapsUrl = (address) => `https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(address)}`

export default function PickupsPage() {
  const toast = useToast()
  const confirm = useConfirm()
  const open = useLoad(() => api('/api/pickups/open'))
  const mine = useLoad(() => api('/api/pickups/mine'))
  const [tab, setTab] = useState('open')

  const refresh = () => { open.reload(); mine.reload() }
  const active = useMemo(() => (mine.data || []).filter((t) => t.status === 'ASSIGNED' || t.status === 'PICKED_UP'), [mine.data])
  const history = useMemo(() => (mine.data || []).filter((t) => t.status === 'DELIVERED' || t.status === 'CANCELLED'), [mine.data])
  const lists = { open: open.data || [], active, history }
  const current = lists[tab]
  const loading = tab === 'open' ? open.loading : mine.loading
  const error = tab === 'open' ? open.error : mine.error

  const act = async (task, action, okMessage) => {
    try { await api(`/api/pickups/${task.id}/${action}`, { method: 'PATCH' }); toast.success(okMessage); refresh() } catch (err) { toast.error(err.message); refresh() }
  }
  const decline = async (t) => {
    if (await confirm({ title: 'Give this task back?', message: 'It becomes available to other volunteers again.', confirmLabel: 'Decline task', cancelLabel: 'Keep it', danger: true })) act(t, 'decline', 'Task released')
  }

  return (
    <div>
      <PageHeader title="Collection tasks" description="Accept a task, collect the food from the donor, then deliver it to the recipient." />
      <div className="mb-6 grid gap-4 sm:grid-cols-3">
        <StatCard icon={Truck} tone="amber" label="Open tasks" value={lists.open.length} />
        <StatCard icon={PackageCheck} tone="violet" label="My active pickups" value={active.length} />
        <StatCard icon={CheckCircle2} tone="brand" label="Delivered by me" value={history.filter((t) => t.status === 'DELIVERED').length} />
      </div>
      <Tabs value={tab} onChange={setTab} tabs={[
        { value: 'open', label: 'Available tasks', count: lists.open.length }, { value: 'active', label: 'My active pickups', count: active.length }, { value: 'history', label: 'History', count: history.length }]} />

      {error && <Alert>{error}</Alert>}
      {loading ? <ListSkeleton /> : current.length === 0 ? (
        <EmptyState icon={Truck} title={tab === 'open' ? 'No open tasks right now' : tab === 'active' ? 'No active pickups' : 'No history yet'}
          description={tab === 'open' ? 'New tasks appear when a donor accepts a request. Check back soon.' : 'Accept a task from the Available tab to get started.'} />
      ) : (
        <ul className="grid gap-4 lg:grid-cols-2">
          {current.map((t) => (
            <li key={t.id}>
              <Card className="flex h-full flex-col gap-4">
                <div className="flex items-start justify-between gap-3">
                  <div><h2 className="text-lg font-semibold text-ink">{t.foodName}</h2><p className="text-sm text-muted">{fmtQty(t.quantity)} {t.unit}</p></div>
                  <StatusBadge status={t.status} />
                </div>
                <ul className="space-y-2 text-sm text-muted">
                  <li className="flex gap-2"><MapPin className="mt-0.5 h-4 w-4 shrink-0" aria-hidden="true" /><span>{t.pickupAddress} <a href={mapsUrl(t.pickupAddress)} target="_blank" rel="noreferrer" className="ml-1 inline-flex items-center gap-1 font-medium text-brand-700 hover:underline dark:text-brand-300">Map<ExternalLink className="h-3 w-3" aria-hidden="true" /></a></span></li>
                  <li className="flex gap-2"><CalendarClock className="mt-0.5 h-4 w-4 shrink-0" aria-hidden="true" />{fmtDateTime(t.pickupFrom)} – {fmtDateTime(t.pickupTo)}</li>
                  {t.collectedAt && <li className="flex gap-2"><PackageCheck className="mt-0.5 h-4 w-4 shrink-0" aria-hidden="true" />Collected {fmtDateTime(t.collectedAt)}</li>}
                  {t.deliveredAt && <li className="flex gap-2"><CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-brand-600" aria-hidden="true" />Delivered {fmtDateTime(t.deliveredAt)}</li>}
                </ul>
                {STEP_INDEX[t.status] !== undefined && <div className="px-2 pb-4"><Stepper steps={STEPS} current={STEP_INDEX[t.status]} /></div>}
                <div className="mt-auto flex flex-wrap gap-2">
                  {t.status === 'OPEN' && <Button onClick={() => act(t, 'accept', 'Task accepted - it is yours')}><Truck className="h-4 w-4" />Accept task</Button>}
                  {t.status === 'ASSIGNED' && <>
                    <Button onClick={() => act(t, 'picked-up', 'Marked as picked up')}><PackageCheck className="h-4 w-4" />Mark picked up</Button>
                    <Button variant="secondary" onClick={() => decline(t)}><Undo2 className="h-4 w-4" />Decline</Button>
                  </>}
                  {t.status === 'PICKED_UP' && <Button onClick={() => act(t, 'delivered', 'Delivered - thank you!')}><CheckCircle2 className="h-4 w-4" />Mark delivered</Button>}
                </div>
              </Card>
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}
