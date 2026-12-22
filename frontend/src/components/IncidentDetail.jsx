import { useCallback, useEffect, useState } from 'react'
import * as api from '../api/client.js'
import EvidenceList from './EvidenceList.jsx'
import { NEXT_STATUS, SEVERITY_LABEL, STATUS_LABEL, formatDate } from './labels.js'

/**
 * Detalle de un incidente: datos, archivos, historial y comentarios.
 * El analista puede asignárselo y cambiar el estado (CU2). Los botones dependen del perfil,
 * pero quien decide es la API: si alguien fuerza la petición, recibe 403, 404 o 409.
 */
export default function IncidentDetail({ id, user, warning, onBack, onChanged }) {
  const [incident, setIncident] = useState(null)
  const [comment, setComment] = useState('')
  const [error, setError] = useState(null)

  const load = useCallback(() => api.getIncident(id).then(setIncident).catch((e) => setError(e.message)), [id])
  useEffect(() => { load() }, [load])

  async function run(action) {
    setError(null)
    try {
      await action()
      await load()
      onChanged()
    } catch (e) {
      setError(e.message)
    }
  }

  async function submitComment(e) {
    e.preventDefault()
    await run(() => api.addComment(id, comment))
    setComment('')
  }

  if (!incident) return <section className="card">{error ? <p className="error">{error}</p> : <p>Cargando…</p>}</section>

  const isAnalyst = user.role === 'ANALYST'
  const assignedToMe = incident.assigneeUsername === user.username
  // El administrador solo consulta: ni comenta ni sube o descarga archivos.
  const canParticipate = user.role === 'EMPLOYEE' || isAnalyst

  return (
    <section className="card">
      <button onClick={onBack}>← Volver</button>
      {warning && <p className="error" role="alert">{warning}</p>}
      {/* Todo el texto que viene del usuario se pinta como texto: React lo escapa (E3). */}
      <h2>#{incident.id} · {incident.title}</h2>
      <dl>
        <dt>Estado</dt><dd><span className={`badge ${incident.status}`}>{STATUS_LABEL[incident.status]}</span></dd>
        <dt>Severidad</dt><dd>{SEVERITY_LABEL[incident.severity]}</dd>
        <dt>Activo afectado</dt><dd>{incident.affectedAsset}</dd>
        <dt>Reportante</dt><dd>{incident.reporterUsername}</dd>
        <dt>Analista</dt><dd>{incident.assigneeUsername ?? 'Sin asignar'}</dd>
        <dt>Creado</dt><dd>{formatDate(incident.createdAt)}</dd>
      </dl>
      <p className="description">{incident.description}</p>

      {isAnalyst && (
        <div className="actions">
          {!assignedToMe && (
            <button onClick={() => run(() => api.assignToMe(id))}>Asignármelo</button>
          )}
          {/* Solo el analista asignado cambia el estado (la API responde 403 a cualquier otro). */}
          {assignedToMe && NEXT_STATUS[incident.status].map((s) => (
            <button key={s} onClick={() => run(() => api.changeStatus(id, s))}>Pasar a «{STATUS_LABEL[s]}»</button>
          ))}
        </div>
      )}
      {error && <p className="error" role="alert">{error}</p>}

      <EvidenceList incidentId={id} evidences={incident.evidences} canTransfer={canParticipate}
                    onUploaded={() => { onChanged(); return load() }} />

      <h3>Historial</h3>
      <ul>
        {incident.history.map((h, idx) => (
          <li key={idx}>
            {formatDate(h.changedAt)} · {h.changedBy}: {h.fromStatus ? `${STATUS_LABEL[h.fromStatus]} → ` : ''}{STATUS_LABEL[h.toStatus]}
          </li>
        ))}
      </ul>

      <h3>Comentarios</h3>
      {incident.comments.length === 0 && <p>Sin comentarios.</p>}
      <ul className="comments">
        {incident.comments.map((c) => (
          <li key={c.id}><strong>{c.authorUsername}</strong> · {formatDate(c.createdAt)}<br />{c.body}</li>
        ))}
      </ul>
      {canParticipate && (
        <form onSubmit={submitComment} className="comment-form">
          <textarea value={comment} onChange={(e) => setComment(e.target.value)} maxLength={2000} rows={2}
                    placeholder="Añadir comentario" required />
          <button type="submit">Comentar</button>
        </form>
      )}
    </section>
  )
}
