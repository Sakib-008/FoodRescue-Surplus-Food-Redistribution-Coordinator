import { useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { Ban, ClipboardList, Trash2, XCircle } from 'lucide-react'
import { Alert, Button, Card, EmptyState, ListSkeleton, PageHeader, Stepper, StatusBadge, Tabs, buttonStyles, useConfirm, useToast } from '../../components/ui'
import { api } from '../../lib/api.js'
import { fmtDateTime, fmtQty, fmtRelative } from '../../lib/format.js'
import { useLoad } from '../../lib/hooks.js'

const STEPS = ['Requested', 'Accepted', 'Collected', 'Delivered']
const STEP_INDEX = { PENDING: 0, ACCEPTED: 1, COMPLETED: 3 }
const GROUPS = {
  pending: (r) => r.status === 'PENDING',
  active: (r) => r.status === 'ACCEPTED',
  completed: (r) => r.status === 'COMPLETED',
  closed: (r) => r.status === 'REJECTED' || r.status === 'CANCELLED',
}

export default function MyRequestsPage() {
  const toast = useToast()
  const confirm = useConfirm()
  const { data, loading, error, reload } = useLoad(() => api('/api/requests/mine'))
  const [tab, setTab] = useState('all')

  const all = data || []
  const counts = useMemo(() => Object.fromEntries([['all', all.length], ...Object.entries(GROUPS).map(([k, fn]) => [k, all.filter(fn).length])]), [all])
  const shown = tab === 'all' ? all : all.filter(GROUPS[tab])

  const cancel = async (r) => {
    const ok = await confirm({ title: 'Cancel this request?', message: r.status === 'ACCEPTED' ? 'The reserved quantity will be released for other recipients and the pickup will be cancelled.' : 'The donor will be told you no longer need it.', confirmLabel: 'Cancel request', cancelLabel: 'Keep request', danger: true })
    if (!ok) return
    try { await api(`/api/requests/${r.id}/cancel`, { method: 'PATCH' }); toast.success('Request cancelled'); reload() } catch (err) { toast.error(err.message) }
  }

  const remove = async (r) => {
    try { await api(`/api/requests/${r.id}`, { method: 'DELETE' }); toast.success('Removed from your list'); reload() } catch (err) { toast.error(err.message) }
  }

  return (
    <div>
      <PageHeader title="My requests" description="Follow each request from submission to delivery."
        actions={<Link to="/browse" className={buttonStyles({ variant: 'secondary' })}>Find more food</Link>} />
      <Tabs value={tab} onChange={setTab} tabs={[
        { value: 'all', label: 'All', count: counts.all }, { value: 'pending', label: 'Awaiting donor', count: counts.pending },
        { value: 'active', label: 'In progress', count: counts.active }, { value: 'completed', label: 'Completed', count: counts.completed },
        { value: 'closed', label: 'Closed', count: counts.closed }]} />

      {error && <Alert>{error}</Alert>}
      {loading ? <ListSkeleton /> : shown.length === 0 ? (
        <EmptyState icon={ClipboardList} title="No requests here" description="Browse available food and request what you need." action={<Link to="/browse" className={buttonStyles({})}>Browse food</Link>} />
      ) : (
        <ul className="space-y-4">
          {shown.map((r) => (
            <li key={r.id}>
              <Card className="space-y-5">
                <div className="flex flex-wrap items-start justify-between gap-3">
                  <div>
                    <Link to={`/donations/${r.donationId}`} className="text-lg font-semibold text-ink hover:text-brand-700 dark:hover:text-brand-300">{r.foodName}</Link>
                    <p className="text-sm text-muted">{fmtQty(r.quantityRequested)} {r.unit} · requested <span title={fmtDateTime(r.createdAt)}>{fmtRelative(r.createdAt)}</span></p>
                  </div>
                  <StatusBadge status={r.status} />
                </div>
                {STEP_INDEX[r.status] !== undefined
                  ? <div className="px-1 pb-4 sm:px-4"><Stepper steps={STEPS} current={STEP_INDEX[r.status]} /></div>
                  : <p className="flex items-center gap-2 text-sm text-muted"><Ban className="h-4 w-4" aria-hidden="true" />{r.status === 'REJECTED' ? 'The donor was unable to accept this request.' : 'You cancelled this request.'}</p>}
                {r.note && <p className="rounded-lg bg-subtle px-3 py-2 text-sm text-muted">“{r.note}”</p>}
                <div className="flex gap-2">
                  {(r.status === 'PENDING' || r.status === 'ACCEPTED') && <Button variant="dangerSoft" size="sm" onClick={() => cancel(r)}><XCircle className="h-3.5 w-3.5" />Cancel request</Button>}
                  {(r.status === 'REJECTED' || r.status === 'CANCELLED') && <Button variant="ghost" size="sm" onClick={() => remove(r)}><Trash2 className="h-3.5 w-3.5" />Remove</Button>}
                </div>
              </Card>
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}
