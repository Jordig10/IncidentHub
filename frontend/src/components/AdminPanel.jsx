import { useCallback, useEffect, useState } from 'react'
import * as api from '../api/client.js'

const ROLES = ['EMPLOYEE', 'ANALYST', 'ADMIN']
const ROLE_LABEL = { EMPLOYEE: 'Empleado', ANALYST: 'Analista', ADMIN: 'Administrador' }
const EMPTY_FORM = { username: '', fullName: '', password: '', role: 'EMPLOYEE' }

/**
 * Acciones propias del Administrador: crear cuentas, cambiar su rol y ver el registro interno.
 * Ocultar este panel a otros perfiles es solo comodidad: quien decide es la API (403).
 */
export default function AdminPanel({ currentUserId }) {
  const [users, setUsers] = useState([])
  const [events, setEvents] = useState([])
  const [form, setForm] = useState(EMPTY_FORM)
  const [error, setError] = useState(null)
  const [message, setMessage] = useState(null)

  const load = useCallback(() => Promise.all([api.getUsers(), api.getAuditLog()])
    .then(([u, e]) => { setUsers(u); setEvents(e) })
    .catch((err) => setError(err.message)), [])
  useEffect(() => { load() }, [load])

  async function run(action, ok) {
    setError(null)
    setMessage(null)
    try {
      await action()
      setMessage(ok)
      await load()
    } catch (err) {
      // Los errores de validación llegan por campo: se muestran junto al mensaje general.
      const fields = err.fieldErrors ? ` (${Object.keys(err.fieldErrors).join(', ')})` : ''
      setError(err.message + fields)
    }
  }

  async function submit(e) {
    e.preventDefault()
    await run(() => api.createUser(form), `Usuario ${form.username} creado`)
    setForm(EMPTY_FORM)
  }

  const set = (field) => (e) => setForm({ ...form, [field]: e.target.value })

  return (
    <section className="card">
      <h2>Usuarios</h2>
      {message && <p className="ok">{message}</p>}
      {error && <p className="error" role="alert">{error}</p>}
      <table>
        <thead><tr><th>Usuario</th><th>Nombre</th><th>Perfil</th><th>Activo</th></tr></thead>
        <tbody>
          {users.map((u) => (
            <tr key={u.id}>
              <td>{u.username}</td><td>{u.fullName}</td>
              <td>
                <select value={u.role} disabled={u.id === currentUserId}
                        onChange={(e) => run(() => api.changeRole(u.id, e.target.value), `Rol de ${u.username} cambiado`)}>
                  {ROLES.map((r) => <option key={r} value={r}>{ROLE_LABEL[r]}</option>)}
                </select>
              </td>
              <td>{u.enabled ? 'Sí' : 'No'}</td>
            </tr>
          ))}
        </tbody>
      </table>

      <h3>Nuevo usuario</h3>
      <form onSubmit={submit} className="inline-form">
        <input placeholder="usuario" value={form.username} onChange={set('username')} required maxLength={50} />
        <input placeholder="Nombre completo" value={form.fullName} onChange={set('fullName')} required maxLength={100} />
        <input type="password" placeholder="Contraseña (mín. 12)" value={form.password} onChange={set('password')}
               required minLength={12} maxLength={72} autoComplete="new-password" />
        <select value={form.role} onChange={set('role')}>
          {ROLES.map((r) => <option key={r} value={r}>{ROLE_LABEL[r]}</option>)}
        </select>
        <button type="submit">Crear</button>
      </form>

      <h2>Registro interno (últimos eventos)</h2>
      <table>
        <thead><tr><th>Fecha</th><th>Acción</th><th>Resultado</th><th>Actor</th><th>Recurso</th><th>Detalle</th><th>Petición</th></tr></thead>
        <tbody>
          {events.map((e) => (
            <tr key={e.id}>
              <td>{new Date(e.occurredAt).toLocaleString()}</td>
              <td>{e.action}</td><td>{e.outcome}</td><td>{e.actorId ?? '-'}</td>
              <td>{e.resourceType ? `${e.resourceType} ${e.resourceId?.slice(0, 8) ?? ''}` : '-'}</td>
              <td>{e.detail ?? ''}</td><td><code>{e.requestId.slice(0, 8)}</code></td>
            </tr>
          ))}
        </tbody>
      </table>
    </section>
  )
}
