import { useMemo, useState } from 'react'
import { AlertTriangle, Check, CheckCircle2, Clock, Inbox, X } from 'lucide-react'
import { Alert, Avatar, Button, Card, EmptyState, ListSkeleton, PageHeader, StatCard, StatusBadge, Tabs, useConfirm, useToast } from '../../components/ui'
import { api } from '../../lib/api.js'
import { fmtDateTime, fmtQty, fmtRelative } from '../../lib/format.js'
import { useLoad } from '../../lib/hooks.js'

const GROUPS = {
  pending: (r) => r.status === 'PENDING',
  progress: (r) => r.status === 'ACCEPTED',
  history: (r) => !['PENDING', 'ACCEPTED'].includes(r.status),
}

export default function IncomingRequestsPage() {
  const toast = useToast()
  const confirm = useConfirm()
  // GET /api/donations/mine is Member 2's endpoint; the requests of each donation are Member 3's.
  const { data, loading, error, reload } = useLoad(async () => {
    const donations = await api('/api/donations/mine')
    const lists = await Promise.all(donations.map(async (d) => (await api(`/api/donations/${d.id}/requests`)).map((r) => ({ ...r, donation: d }))))
    return lists.flat().sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt))
  })
  const [tab, setTab] = useState('pending')

  const all = data || []
  const counts = useMemo(() => Object.fromEntries(Object.entries(GROUPS).map(([k, fn]) => [k, all.filter(fn).length])), [all])
  const shown = all.filter(GROUPS[tab])

  const accept = async (r) => {
    try { await api(`/api/requests/${r.id}/accept`, { method: 'PATCH' }); toast.success(`Accepted - ${fmtQty(r.quantityRequested)} ${r.unit} reserved for ${r.recipientName}`); reload() } catch (err) { toast.error(err.message); reload() }
  }
  const reject = async (r) => {
    if (!(await confirm({ title: 'Decline this request?', message: `${r.recipientName} will be notified that you cannot fulfil it.`, confirmLabel: 'Decline', cancelLabel: 'Back', danger: true }))) return
    try { await api(`/api/requests/${r.id}/reject`, { method: 'PATCH' }); toast.info('Request declined'); reload() } catch (err) { toast.error(err.message) }
  }

  return (
    <div>
      <PageHeader title="Incoming requests" description="Accepting a request reserves that quantity and opens a pickup task for volunteers." />
      <div className="mb-6 grid gap-4 sm:grid-cols-3">
        <StatCard icon={Clock} tone="amber" label="Waiting for you" value={counts.pending || 0} />
        <StatCard icon={CheckCircle2} tone="brand" label="Accepted, in progress" value={counts.progress || 0} />
        <StatCard icon={Inbox} tone="sky" label="All requests received" value={all.length} />
      </div>
      <Tabs value={tab} onChange={setTab} tabs={[
        { value: 'pending', label: 'Needs action', count: counts.pending }, { value: 'progress', label: 'In progress', count: counts.progress }, { value: 'history', label: 'History', count: counts.history }]} />

      {error && <Alert>{error}</Alert>}
      {loading ? <ListSkeleton /> : shown.length === 0 ? (
        <EmptyState icon={Inbox} title={tab === 'pending' ? 'No requests waiting' : 'Nothing here yet'} description="When recipients request your donations, they appear here." />
      ) : (
        <ul className="space-y-4">
          {shown.map((r) => {
            const tooMuch = r.status === 'PENDING' && Number(r.quantityRequested) > Number(r.donation.quantityAvailable)
            return (
              <li key={r.id}>
                <Card className="space-y-4">
                  <div className="flex flex-wrap items-start justify-between gap-3">
                    <div className="flex items-center gap-3">
                      <Avatar name={r.recipientName} />
                      <div><p className="font-semibold text-ink">{r.recipientName}</p><p className="text-sm text-muted" title={fmtDateTime(r.createdAt)}>requested {fmtRelative(r.createdAt)}</p></div>
                    </div>
                    <StatusBadge status={r.status} />
                  </div>
                  <div className="grid gap-3 rounded-lg bg-subtle p-4 text-sm sm:grid-cols-3">
                    <div><p className="text-xs uppercase tracking-wide text-muted">Donation</p><p className="font-medium text-ink">{r.foodName}</p></div>
                    <div><p className="text-xs uppercase tracking-wide text-muted">Requested</p><p className="font-medium text-ink">{fmtQty(r.quantityRequested)} {r.unit}</p></div>
                    <div><p className="text-xs uppercase tracking-wide text-muted">Still available</p><p className="font-medium text-ink">{fmtQty(r.donation.quantityAvailable)} {r.unit}</p></div>
                  </div>
                  {r.note && <p className="text-sm text-muted">“{r.note}”</p>}
                  {tooMuch && <Alert title="Not enough left">Other accepted requests already reserved part of this donation, so accepting this one will fail.</Alert>}
                  <div className="flex flex-wrap gap-2">
                    {r.status === 'PENDING' && <>
                      <Button size="sm" onClick={() => accept(r)} disabled={tooMuch}><Check className="h-4 w-4" />Accept</Button>
                      <Button variant="secondary" size="sm" onClick={() => reject(r)}><X className="h-4 w-4" />Decline</Button>
                    </>}
                  </div>
                </Card>
              </li>
            )
          })}
        </ul>
      )}
    </div>
  )
}
