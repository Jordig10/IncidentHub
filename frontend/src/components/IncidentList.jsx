import { STATUS_LABEL, SEVERITY_LABEL, formatDate } from './labels.js'

/** Listado de incidentes (R03). Lo que llega ya viene filtrado por la API según el perfil. */
export default function IncidentList({ incidents, status, onStatusChange, onSelect, title }) {
  return (
    <section className="card">
      <div className="row">
        <h2>{title}</h2>
        <label className="inline">Estado
          <select value={status} onChange={(e) => onStatusChange(e.target.value)}>
            <option value="">Todos</option>
            {Object.entries(STATUS_LABEL).map(([v, l]) => <option key={v} value={v}>{l}</option>)}
          </select>
        </label>
      </div>
      {incidents.length === 0 ? <p>No hay incidentes.</p> : (
        <table>
          <thead>
            <tr><th>#</th><th>Título</th><th>Severidad</th><th>Estado</th><th>Reportante</th><th>Analista</th><th>Actualizado</th></tr>
          </thead>
          <tbody>
            {incidents.map((i) => (
              <tr key={i.id} className="clickable" onClick={() => onSelect(i.id)}>
                <td>{i.id}</td><td>{i.title}</td><td>{SEVERITY_LABEL[i.severity]}</td>
                <td><span className={`badge ${i.status}`}>{STATUS_LABEL[i.status]}</span></td>
                <td>{i.reporterUsername}</td><td>{i.assigneeUsername ?? '-'}</td><td>{formatDate(i.updatedAt)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  )
}
