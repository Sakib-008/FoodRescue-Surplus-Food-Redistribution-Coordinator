import { useState } from 'react'
import { LocateFixed } from 'lucide-react'
import { Alert, Button, Drawer, Field, Input, Select, Textarea, cx, useToast } from '../../components/ui'
import { api } from '../../lib/api.js'
import { useLoad } from '../../lib/hooks.js'
import { fromLocalInput, getBrowserLocation, hoursFromNow, toLocalInput } from '../../lib/format.js'

const UNITS = ['portions', 'kg', 'g', 'l', 'packs', 'pieces', 'boxes']

const blank = (user) => ({
  foodName: '', categoryId: '', description: '', quantity: '', unit: 'portions',
  expiryAt: toLocalInput(hoursFromNow(8)), pickupFrom: toLocalInput(hoursFromNow(1)), pickupTo: toLocalInput(hoursFromNow(5)),
  pickupAddress: user?.address || '', lat: user?.lat ?? '', lng: user?.lng ?? '', storageConditions: '', allergenIds: [], allergenNotes: '',
})
const fromDonation = (d) => ({
  foodName: d.foodName, categoryId: d.categoryId, description: d.description || '', quantity: d.quantityTotal, unit: d.unit,
  expiryAt: toLocalInput(d.expiryAt), pickupFrom: toLocalInput(d.pickupFrom), pickupTo: toLocalInput(d.pickupTo),
  pickupAddress: d.pickupAddress, lat: d.lat ?? '', lng: d.lng ?? '', storageConditions: d.storageConditions || '', allergenIds: (d.allergens || []).map((a) => a.id), allergenNotes: d.allergenNotes || '',
})

function Section({ title, description, children }) {
  return (
    <section className="border-b border-line pb-6 last:border-0 last:pb-0">
      <h3 className="text-sm font-semibold text-ink">{title}</h3>
      {description && <p className="mb-4 text-xs text-muted">{description}</p>}
      <div className="mt-4 grid gap-4 sm:grid-cols-2">{children}</div>
    </section>
  )
}

/** Slide-over form for creating / editing a donation. Mount it with a `key` so state resets per donation. */
export default function DonationFormDrawer({ open, donation, categories, user, onClose, onSaved }) {
  const toast = useToast()
  const [form, setForm] = useState(donation ? fromDonation(donation) : blank(user))
  const allergens = useLoad(() => api('/api/allergens'))
  const [error, setError] = useState('')
  const [fields, setFields] = useState({})
  const [busy, setBusy] = useState(false)
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value })
  const toggleAllergen = (id) => setForm((f) => ({
    ...f, allergenIds: f.allergenIds.includes(id) ? f.allergenIds.filter((x) => x !== id) : [...f.allergenIds, id],
  }))

  const locate = async () => {
    try { const { lat, lng } = await getBrowserLocation(); setForm((f) => ({ ...f, lat: lat.toFixed(5), lng: lng.toFixed(5) })) } catch (err) { toast.error(err.message) }
  }

  const submit = async (e) => {
    e.preventDefault(); setBusy(true); setError(''); setFields({})
    try {
      const body = {
        foodName: form.foodName, categoryId: Number(form.categoryId), description: form.description || null,
        quantity: Number(form.quantity), unit: form.unit,
        expiryAt: fromLocalInput(form.expiryAt), pickupFrom: fromLocalInput(form.pickupFrom), pickupTo: fromLocalInput(form.pickupTo),
        pickupAddress: form.pickupAddress, lat: form.lat === '' ? null : Number(form.lat), lng: form.lng === '' ? null : Number(form.lng),
        storageConditions: form.storageConditions || null, allergenIds: form.allergenIds, allergenNotes: form.allergenNotes || null,
      }
      const saved = donation ? await api(`/api/donations/${donation.id}`, { method: 'PUT', body }) : await api('/api/donations', { method: 'POST', body })
      toast.success(donation ? 'Donation updated' : 'Donation published')
      onSaved()
    } catch (err) { setError(err.message); setFields(err.fields || {}) } finally { setBusy(false) }
  }

  return (
    <Drawer open={open} onClose={onClose} title={donation ? 'Edit donation' : 'Post a donation'}
      description="Be specific: clear details help recipients and volunteers collect the right food safely."
      footer={<>
        <Button variant="secondary" onClick={onClose}>Cancel</Button>
        <Button type="submit" form="donation-form" loading={busy}>{donation ? 'Save changes' : 'Publish donation'}</Button>
      </>}>
      <form id="donation-form" onSubmit={submit} className="space-y-6">
        <Alert>{error}</Alert>
        <Section title="What are you donating?">
          <Field label="Food name" required error={fields.foodName} className="sm:col-span-2"><Input placeholder="e.g. Vegetable biryani" value={form.foodName} onChange={set('foodName')} /></Field>
          <Field label="Category" required error={fields.categoryId}>
            <Select value={form.categoryId} onChange={set('categoryId')}><option value="">Select a category…</option>{categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}</Select>
          </Field>
          <div className="grid grid-cols-[1fr_auto] gap-3">
            <Field label="Quantity" required error={fields.quantity}><Input type="number" min="0.01" step="0.01" value={form.quantity} onChange={set('quantity')} /></Field>
            <Field label="Unit"><Select value={form.unit} onChange={set('unit')}>{UNITS.map((u) => <option key={u}>{u}</option>)}</Select></Field>
          </div>
          <Field label="Description" className="sm:col-span-2"><Textarea placeholder="How was it prepared, how is it packed?" value={form.description} onChange={set('description')} /></Field>
        </Section>
        <Section title="Timing" description="Food can only be requested until it expires; the pickup window must end before then.">
          <Field label="Expires at" required error={fields.expiryAt}><Input type="datetime-local" value={form.expiryAt} onChange={set('expiryAt')} /></Field>
          <span className="hidden sm:block" />
          <Field label="Pickup window starts" required><Input type="datetime-local" value={form.pickupFrom} onChange={set('pickupFrom')} /></Field>
          <Field label="Pickup window ends" required><Input type="datetime-local" value={form.pickupTo} onChange={set('pickupTo')} /></Field>
        </Section>
        <Section title="Pickup location" description="Coordinates enable distance filtering for recipients.">
          <Field label="Address" required error={fields.pickupAddress} className="sm:col-span-2"><Input value={form.pickupAddress} onChange={set('pickupAddress')} /></Field>
          <Field label="Latitude"><Input type="number" step="any" value={form.lat} onChange={set('lat')} /></Field>
          <Field label="Longitude"><Input type="number" step="any" value={form.lng} onChange={set('lng')} /></Field>
          <div className="sm:col-span-2"><Button variant="secondary" size="sm" onClick={locate}><LocateFixed className="h-4 w-4" />Use my current location</Button></div>
        </Section>
        <Section title="Food safety" description="Shown prominently to recipients.">
          <Field label="Storage conditions" hint="e.g. keep refrigerated below 5 °C"><Input value={form.storageConditions} onChange={set('storageConditions')} /></Field>
          <Field label="Other allergen notes" hint="Anything not in the list below"><Input value={form.allergenNotes} onChange={set('allergenNotes')} /></Field>
          <fieldset className="sm:col-span-2">
            <legend className="mb-2 text-sm font-medium text-ink">Contains</legend>
            <div className="flex flex-wrap gap-2">
              {(allergens.data || []).map((a) => (
                <label key={a.id} className={cx('cursor-pointer rounded-full border px-3 py-1 text-sm',
                  form.allergenIds.includes(a.id) ? 'border-amber-500 bg-amber-50 text-amber-800 dark:bg-amber-500/15 dark:text-amber-200' : 'border-line text-ink hover:bg-subtle')}>
                  <input type="checkbox" className="sr-only" checked={form.allergenIds.includes(a.id)} onChange={() => toggleAllergen(a.id)} />
                  {a.name}
                </label>
              ))}
            </div>
          </fieldset>
        </Section>
      </form>
    </Drawer>
  )
}
