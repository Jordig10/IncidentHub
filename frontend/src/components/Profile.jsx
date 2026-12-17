const ROLE_LABEL = {
  EMPLOYEE: 'Empleado',
  ANALYST: 'Analista',
  ADMIN: 'Administrador',
}

/** Datos del usuario leídos de la base de la aplicación a través de GET /api/me. */
export default function Profile({ user }) {
  return (
    <section className="card">
      <h2>Mi perfil</h2>
      <dl>
        <dt>Nombre</dt><dd>{user.fullName}</dd>
        <dt>Usuario</dt><dd>{user.username}</dd>
        <dt>Perfil</dt><dd>{ROLE_LABEL[user.role] ?? user.role}</dd>
      </dl>
    </section>
  )
}
