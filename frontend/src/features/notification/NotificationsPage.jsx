import { useState } from 'react'
import { BellOff, CheckCheck } from 'lucide-react'
import { Alert, Button, Card, EmptyState, ListSkeleton, PageHeader, Pagination, Tabs, cx, useToast } from '../../components/ui'
import NotificationIcon from '../../components/layout/NotificationIcon.jsx'
import { api } from '../../lib/api.js'
import { fmtDateTime, fmtRelative } from '../../lib/format.js'
import { useLoad } from '../../lib/hooks.js'

export default function NotificationsPage() {
  const toast = useToast()
  const [page, setPage] = useState(0)
  const [tab, setTab] = useState('all')
  const { data, loading, error, reload } = useLoad(() => api('/api/notifications', { params: { page, size: 15 } }), [page])

  const items = (data?.content || []).filter((n) => tab === 'all' || !n.read)
  const unread = (data?.content || []).filter((n) => !n.read).length

  const markRead = async (n) => {
    if (n.read) return
    try { await api(`/api/notifications/${n.id}/read`, { method: 'PATCH' }); reload() } catch (err) { toast.error(err.message) }
  }
  const markAll = async () => {
    try { await api('/api/notifications/read-all', { method: 'PATCH' }); toast.success('All notifications marked as read'); reload() } catch (err) { toast.error(err.message) }
  }

  return (
    <div className="mx-auto max-w-3xl">
      <PageHeader title="Notifications" description="Updates about your donations, requests and pickups."
        actions={<Button variant="secondary" onClick={markAll} disabled={!unread}><CheckCheck className="h-4 w-4" />Mark all as read</Button>} />
      <Tabs value={tab} onChange={setTab} tabs={[{ value: 'all', label: 'All' }, { value: 'unread', label: 'Unread', count: unread }]} />
      {error && <Alert>{error}</Alert>}
      {loading ? <ListSkeleton rows={5} /> : items.length === 0 ? (
        <EmptyState icon={BellOff} title={tab === 'unread' ? 'No unread notifications' : "You're all caught up"} description="We'll let you know when something happens." />
      ) : (
        <ul className="space-y-3">
          {items.map((n) => (
            <li key={n.id}>
              <Card padded={false}>
                <button type="button" onClick={() => markRead(n)} className={cx('flex w-full items-start gap-4 rounded-xl p-4 text-left transition-colors hover:bg-subtle/60', !n.read && 'bg-brand-50/60 dark:bg-brand-500/5')}>
                  <NotificationIcon type={n.type} />
                  <span className="min-w-0 flex-1">
                    <span className={cx('block text-sm', n.read ? 'text-muted' : 'font-medium text-ink')}>{n.message}</span>
                    <span className="mt-1 block text-xs text-muted" title={fmtDateTime(n.createdAt)}>{fmtRelative(n.createdAt)}</span>
                  </span>
                  {!n.read && <span className="mt-2 h-2.5 w-2.5 shrink-0 rounded-full bg-brand-600" aria-label="Unread" />}
                </button>
              </Card>
            </li>
          ))}
        </ul>
      )}
      {data && <Pagination page={data.page} totalPages={data.totalPages} onChange={setPage} />}
    </div>
  )
}
