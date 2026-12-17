import { useState } from 'react'
import * as api from './api/client.js'
import LoginForm from './components/LoginForm.jsx'
import Profile from './components/Profile.jsx'
import AdminPanel from './components/AdminPanel.jsx'
import IncidentsView from './components/IncidentsView.jsx'
import './App.css'

/** Controlador de la SPA: gestiona la sesión y decide qué vista mostrar. */
export default function App() {
  const [user, setUser] = useState(null)
  const [error, setError] = useState(null)

  async function handleLogin(username, password) {
    setError(null)
    try {
      await api.login(username, password)
      setUser(await api.getMe())   // dato leído de la base de la app vía API
    } catch (err) {
      setError(err.message)
    }
  }

  async function handleLogout() {
    await api.logout().catch(() => {})
    setUser(null)
  }

  return (
    <main>
      <header>
        <h1>IncidentHub</h1>
        {user && <button onClick={handleLogout}>Cerrar sesión</button>}
      </header>

      {!user && <LoginForm onLogin={handleLogin} error={error} />}

      {user && (
        <>
          <Profile user={user} />
          <IncidentsView user={user} />
          {user.role === 'ADMIN' && <AdminPanel currentUserId={user.id} />}
        </>
      )}
    </main>
  )
}
