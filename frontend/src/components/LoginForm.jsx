import { useState } from 'react'

export default function LoginForm({ onLogin, error }) {
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [busy, setBusy] = useState(false)

  async function handleSubmit(e) {
    e.preventDefault()
    setBusy(true)
    try {
      await onLogin(username, password)
    } finally {
      setBusy(false)
      setPassword('')
    }
  }

  return (
    <form className="card" onSubmit={handleSubmit}>
      <h2>Iniciar sesión</h2>
      <label>
        Usuario
        <input value={username} onChange={(e) => setUsername(e.target.value)}
               autoComplete="username" maxLength={50} required />
      </label>
      <label>
        Contraseña
        <input type="password" value={password} onChange={(e) => setPassword(e.target.value)}
               autoComplete="current-password" maxLength={128} required />
      </label>
      {/* React escapa el texto: los mensajes del servidor nunca se interpretan como HTML (E3). */}
      {error && <p className="error" role="alert">{error}</p>}
      <button type="submit" disabled={busy}>{busy ? 'Entrando…' : 'Entrar'}</button>
    </form>
  )
}
