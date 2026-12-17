import { useState } from 'react'
import { createIncident } from '../api/client.js'
import { SEVERITY_LABEL } from './labels.js'

const EMPTY = { title: '', description: '', affectedAsset: '', severity: 'MEDIUM' }

/** CU1: el empleado reporta un incidente. La validación definitiva la hace la API. */
export default function NewIncidentForm({ onCreated }) {
  const [form, setForm] = useState(EMPTY)
  const [errors, setErrors] = useState(null)
  const [busy, setBusy] = useState(false)

  const set = (field) => (e) => setForm({ ...form, [field]: e.target.value })

  async function handleSubmit(e) {
    e.preventDefault()
    setBusy(true)
    setErrors(null)
    try {
      const created = await createIncident(form)
      setForm(EMPTY)
      onCreated(created)
    } catch (err) {
      setErrors(err.fieldErrors ? Object.entries(err.fieldErrors).map(([k, v]) => `${k}: ${v}`) : [err.message])
    } finally {
      setBusy(false)
    }
  }

  return (
    <form className="card" onSubmit={handleSubmit}>
      <h2>Reportar incidente</h2>
      <label>Título
        <input value={form.title} onChange={set('title')} maxLength={120} required />
      </label>
      <label>Activo afectado
        <input value={form.affectedAsset} onChange={set('affectedAsset')} maxLength={120} required />
      </label>
      <label>Severidad
        <select value={form.severity} onChange={set('severity')}>
          {Object.entries(SEVERITY_LABEL).map(([v, l]) => <option key={v} value={v}>{l}</option>)}
        </select>
      </label>
      <label>Descripción
        <textarea value={form.description} onChange={set('description')} maxLength={4000} rows={4} required />
      </label>
      {errors && <ul className="error" role="alert">{errors.map((m) => <li key={m}>{m}</li>)}</ul>}
      <button type="submit" disabled={busy}>{busy ? 'Enviando…' : 'Reportar'}</button>
    </form>
  )
}
