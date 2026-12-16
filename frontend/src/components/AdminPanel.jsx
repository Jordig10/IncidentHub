import { useEffect, useState } from 'react'
import { getAuditLog, getUsers } from '../api/client.js'

/**
 * Acción propia del Administrador: ver cuentas y el registro interno.
 * Ocultar este panel a otros perfiles es solo comodidad: quien decide es la API (403).
 */
export default function AdminPanel() {
  const [users, setUsers] = useState([])
  const [events, setEvents] = useState([])
  const [error, setError] = useState(null)

  useEffect(() => {
    Promise.all([getUsers(), getAuditLog()])
      .then(([u, e]) => { setUsers(u); setEvents(e) })
      .catch((err) => setError(err.message))
  }, [])

  if (error) return <p className="error">{error}</p>

  return (
    <section className="card">
      <h2>Usuarios</h2>
      <table>
        <thead><tr><th>Usuario</th><th>Nombre</th><th>Perfil</th><th>Activo</th></tr></thead>
        <tbody>
          {users.map((u) => (
            <tr key={u.id}><td>{u.username}</td><td>{u.fullName}</td><td>{u.role}</td><td>{u.enabled ? 'Sí' : 'No'}</td></tr>
          ))}
        </tbody>
      </table>

      <h2>Registro interno (últimos eventos)</h2>
      <table>
        <thead><tr><th>Fecha</th><th>Acción</th><th>Resultado</th><th>Actor</th><th>Detalle</th><th>Petición</th></tr></thead>
        <tbody>
          {events.map((e) => (
            <tr key={e.id}>
              <td>{new Date(e.occurredAt).toLocaleString()}</td>
              <td>{e.action}</td><td>{e.outcome}</td><td>{e.actorId ?? '-'}</td>
              <td>{e.detail ?? ''}</td><td><code>{e.requestId.slice(0, 8)}</code></td>
            </tr>
          ))}
        </tbody>
      </table>
    </section>
  )
}
