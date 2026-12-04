import { useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { AlertTriangle, ArrowLeft, CalendarClock, CheckCircle2, MapPin, Minus, Plus, Send, Snowflake } from 'lucide-react'
import { Alert, Button, Card, EmptyState, Field, Input, ListSkeleton, PageHeader, StatusBadge, Textarea, buttonStyles, useToast } from '../../components/ui'
import { api } from '../../lib/api.js'
import { allergenText, fmtDateTime, fmtQty } from '../../lib/format.js'
import { useLoad } from '../../lib/hooks.js'
import ExpiryChip from '../../components/food/ExpiryChip.jsx'
import FoodImage from '../../components/food/FoodImage.jsx'

export default function RequestDonationPage() {
  const { id } = useParams()
  const navigate = useNavigate()
  const toast = useToast()
  const { data: d, loading, error: loadError } = useLoad(() => api(`/api/donations/${id}`), [id])
  const [qty, setQty] = useState('')
  const [note, setNote] = useState('')
  const [error, setError] = useState('')
  const [fields, setFields] = useState({})
  const [busy, setBusy] = useState(false)

  if (loading) return <ListSkeleton rows={3} />
  if (loadError) return <EmptyState icon={AlertTriangle} title="Donation not found" description={loadError} action={<Link to="/browse" className={buttonStyles({})}>Browse food</Link>} />

  const max = Number(d.quantityAvailable)
  const step = (delta) => setQty(String(Math.min(max, Math.max(0, Number(qty || 0) + delta))))
  const requestable = d.status === 'AVAILABLE'

  const submit = async (e) => {
    e.preventDefault(); setBusy(true); setError(''); setFields({})
    try {
      await api(`/api/donations/${id}/requests`, { method: 'POST', body: { quantity: Number(qty), note: note || null } })
      toast.success('Request sent - the donor has been notified')
      navigate('/recipient/requests')
    } catch (err) { setError(err.message); setFields(err.fields || {}) } finally { setBusy(false) }
  }

  return (
    <div className="mx-auto max-w-5xl">
      <Link to={`/donations/${id}`} className="mb-5 inline-flex items-center gap-1.5 text-sm font-medium text-muted hover:text-ink"><ArrowLeft className="h-4 w-4" />Back to donation</Link>
      <PageHeader title="Request food" description="Tell the donor how much you need. They will accept or decline, and a volunteer will arrange the pickup." />
      <div className="grid gap-6 lg:grid-cols-[1fr_1.1fr]">
        <Card padded={false} className="self-start overflow-hidden">
          <div className="h-48"><FoodImage category={d.categoryName} alt={d.foodName} /></div>
          <div className="space-y-3 p-5 text-sm">
            <div className="flex items-start justify-between gap-2"><div><h2 className="text-lg font-semibold text-ink">{d.foodName}</h2><p className="text-muted">{d.categoryName}</p></div><StatusBadge status={d.status} /></div>
            <ExpiryChip iso={d.expiryAt} />
            <p><b className="text-ink">{fmtQty(d.quantityAvailable)} {d.unit}</b> <span className="text-muted">available</span></p>
            <ul className="space-y-2 text-muted">
              <li className="flex gap-2"><MapPin className="mt-0.5 h-4 w-4 shrink-0" aria-hidden="true" />{d.pickupAddress}</li>
              <li className="flex gap-2"><CalendarClock className="mt-0.5 h-4 w-4 shrink-0" aria-hidden="true" />{fmtDateTime(d.pickupFrom)} – {fmtDateTime(d.pickupTo)}</li>
              {d.storageConditions && <li className="flex gap-2"><Snowflake className="mt-0.5 h-4 w-4 shrink-0" aria-hidden="true" />{d.storageConditions}</li>}
              {allergenText(d) && <li className="flex gap-2 font-medium text-amber-700 dark:text-amber-300"><AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" aria-hidden="true" />Allergens: {allergenText(d)}</li>}
            </ul>
          </div>
        </Card>

        {!requestable ? <Alert>This donation is {d.status.toLowerCase()} and can no longer be requested.</Alert> : (
          <Card>
            <form onSubmit={submit} className="space-y-5">
              <Alert>{error}</Alert>
              <Field label={`How much do you need? (${d.unit})`} required error={fields.quantity} hint={`Up to ${fmtQty(max)} ${d.unit}`}>
                <div className="flex items-center gap-2">
                  <Button variant="secondary" onClick={() => step(-1)} aria-label="Decrease quantity"><Minus className="h-4 w-4" /></Button>
                  <Input type="number" min="0.01" max={max} step="0.01" className="text-center text-lg font-semibold" value={qty} onChange={(e) => setQty(e.target.value)} />
                  <Button variant="secondary" onClick={() => step(1)} aria-label="Increase quantity"><Plus className="h-4 w-4" /></Button>
                </div>
              </Field>
              <div className="flex flex-wrap gap-2">
                {[0.25, 0.5, 1].map((p) => <Button key={p} variant="soft" size="sm" onClick={() => setQty(String(Math.max(0.01, +(max * p).toFixed(2))))}>{p === 1 ? 'All available' : `${p * 100}%`}</Button>)}
              </div>
              <Field label="Note for the donor" hint="Optional: who is it for, any collection details?"><Textarea value={note} onChange={(e) => setNote(e.target.value)} maxLength={500} /></Field>
              <ol className="space-y-2 rounded-lg bg-subtle p-4 text-sm text-muted">
                {['The donor reviews your request', 'If accepted, the quantity is reserved for you', 'A volunteer collects and delivers it', 'You confirm and can rate the donor'].map((t) => <li key={t} className="flex gap-2"><CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-brand-600" aria-hidden="true" />{t}</li>)}
              </ol>
              <Button type="submit" size="lg" loading={busy} disabled={!qty} className="w-full"><Send className="h-4 w-4" />Send request</Button>
            </form>
          </Card>
        )}
      </div>
    </div>
  )
}
