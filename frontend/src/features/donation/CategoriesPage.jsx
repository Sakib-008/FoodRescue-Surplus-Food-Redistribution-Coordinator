import { useState } from 'react'
import { Check, Pencil, Plus, Tags, Trash2, X } from 'lucide-react'
import { Alert, Button, Card, EmptyState, Input, ListSkeleton, PageHeader, useConfirm, useToast } from '../../components/ui'
import { api } from '../../lib/api.js'
import { useLoad } from '../../lib/hooks.js'

/** Admin CRUD for food categories (GET/POST/PUT/DELETE /api/categories). */
export default function CategoriesPage() {
  const toast = useToast()
  const confirm = useConfirm()
  const { data, loading, error, reload } = useLoad(() => api('/api/categories'))
  const [name, setName] = useState('')
  const [editing, setEditing] = useState(null) // { id, name }

  const run = async (fn, ok) => {
    try { await fn(); toast.success(ok); reload(); return true } catch (err) { toast.error(err.message); return false }
  }
  const add = async (e) => {
    e.preventDefault()
    if (await run(() => api('/api/categories', { method: 'POST', body: { name } }), `Added "${name}"`)) setName('')
  }
  const save = async () => {
    if (await run(() => api(`/api/categories/${editing.id}`, { method: 'PUT', body: { name: editing.name } }), 'Category renamed')) setEditing(null)
  }
  const remove = async (c) => {
    if (!(await confirm({ title: `Delete "${c.name}"?`, message: 'Categories used by a donation cannot be deleted.', confirmLabel: 'Delete', danger: true }))) return
    run(() => api(`/api/categories/${c.id}`, { method: 'DELETE' }), 'Category deleted')
  }

  return (
    <div className="mx-auto max-w-2xl">
      <PageHeader title="Food categories" description="Donors pick one of these when they post food." />
      <Card className="mb-6">
        <form onSubmit={add} className="flex gap-3">
          <Input value={name} onChange={(e) => setName(e.target.value)} placeholder="New category name" maxLength={80} aria-label="New category name" />
          <Button type="submit" disabled={!name.trim()}><Plus className="h-4 w-4" />Add</Button>
        </form>
      </Card>
      {error && <Alert>{error}</Alert>}
      {loading ? <ListSkeleton rows={4} /> : !data?.length ? <EmptyState icon={Tags} title="No categories yet" /> : (
        <Card padded={false} className="divide-y divide-line">
          {data.map((c) => (
            <div key={c.id} className="flex items-center gap-3 px-5 py-3">
              {editing?.id === c.id ? (
                <>
                  <Input value={editing.name} onChange={(e) => setEditing({ ...editing, name: e.target.value })} aria-label="Category name" autoFocus />
                  <Button size="sm" onClick={save} aria-label="Save"><Check className="h-4 w-4" /></Button>
                  <Button size="sm" variant="ghost" onClick={() => setEditing(null)} aria-label="Cancel"><X className="h-4 w-4" /></Button>
                </>
              ) : (
                <>
                  <span className="flex-1 font-medium text-ink">{c.name}</span>
                  <Button size="sm" variant="ghost" onClick={() => setEditing({ id: c.id, name: c.name })} aria-label={`Rename ${c.name}`}><Pencil className="h-4 w-4" /></Button>
                  <Button size="sm" variant="ghost" onClick={() => remove(c)} aria-label={`Delete ${c.name}`}><Trash2 className="h-4 w-4" /></Button>
                </>
              )}
            </div>
          ))}
        </Card>
      )}
    </div>
  )
}
