import { useState } from 'react'
import { checkFileSize, createIncident, uploadEvidence } from '../api/client.js'
import { ACCEPTED_FILES, SEVERITY_LABEL } from './labels.js'

const EMPTY = { title: '', description: '', affectedAsset: '', severity: 'MEDIUM' }

/** CU1: el empleado reporta un incidente, con un archivo si quiere (R04). La validación definitiva la hace la API. */
export default function NewIncidentForm({ onCreated }) {
  const [form, setForm] = useState(EMPTY)
  const [file, setFile] = useState(null)
  const [errors, setErrors] = useState(null)
  const [busy, setBusy] = useState(false)

  const set = (field) => (e) => setForm({ ...form, [field]: e.target.value })

  async function handleSubmit(e) {
    e.preventDefault()
    setBusy(true)
    setErrors(null)
    try {
      if (file) checkFileSize(file)
      const created = await createIncident(form)
      onCreated(created, file ? await uploadFile(created.id) : null)
    } catch (err) {
      setErrors(err.fieldErrors ? Object.entries(err.fieldErrors).map(([k, v]) => `${k}: ${v}`) : [err.message])
    } finally {
      setBusy(false)
    }
  }

  /** El incidente ya existe: si falla la subida, devuelve un aviso en lugar de un error. */
  async function uploadFile(incidentId) {
    try {
      await uploadEvidence(incidentId, file)
      return null
    } catch (err) {
      return `El incidente se ha creado, pero el archivo no se ha subido. Motivo: ${err.message}`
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
      <label>Archivo (opcional: PNG, JPEG o PDF, máximo 5 MB)
        <input type="file" accept={ACCEPTED_FILES} onChange={(e) => setFile(e.target.files[0] ?? null)} />
      </label>
      {errors && <ul className="error" role="alert">{errors.map((m) => <li key={m}>{m}</li>)}</ul>}
      <button type="submit" disabled={busy}>{busy ? 'Enviando…' : 'Reportar'}</button>
    </form>
  )
}
