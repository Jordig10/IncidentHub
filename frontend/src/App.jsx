import { useState } from 'react'
import * as api from './api/client.js'
import AppLayout from './components/AppLayout.jsx'
import AuditLog from './components/AuditLog.jsx'
import IncidentsView from './components/IncidentsView.jsx'
import LoginForm from './components/LoginForm.jsx'
import Profile from './components/Profile.jsx'
import UsersPanel from './components/UsersPanel.jsx'

/** Controlador de la SPA: gestiona la sesión y decide qué vista mostrar. */
export default function App() {
  const [user, setUser] = useState(null)
  const [error, setError] = useState(null)
  const [view, setView] = useState({ name: 'incidents', visit: 0 })

  // "visit" cambia en cada clic: pulsar "Incidentes" desde un detalle vuelve a la lista.
  const goTo = (name) => setView((v) => ({ name, visit: v.visit + 1 }))

  async function handleLogin(username, password) {
    setError(null)
    try {
      await api.login(username, password)
      setUser(await api.getMe())   // dato leído de la base de la app vía API
      goTo('incidents')
    } catch (err) {
      setError(err.message)
    }
  }

  async function handleLogout() {
    await api.logout().catch(() => {})
    setUser(null)
  }

  if (!user) return <LoginForm onLogin={handleLogin} error={error} />

  // Ocultar vistas a otros perfiles es solo comodidad: quien decide es la API (403).
  const isAdmin = user.role === 'ADMIN'
  return (
    <AppLayout user={user} view={view.name} onNavigate={goTo} onLogout={handleLogout}>
      {(view.name === 'incidents' || view.name === 'new') && (
        <IncidentsView key={view.visit} user={user} startWithForm={view.name === 'new'}
                       onNew={() => goTo('new')} onList={() => goTo('incidents')} />
      )}
      {view.name === 'users' && isAdmin && <UsersPanel currentUserId={user.id} />}
      {view.name === 'audit' && isAdmin && <AuditLog />}
      {view.name === 'profile' && <Profile user={user} />}
    </AppLayout>
  )
}
