// Cliente de la API REST (capa de modelo/servicio del frontend).
// El token se guarda SOLO en memoria (no en localStorage) para que un script inyectado
// no pueda leerlo de forma persistente (E1). Al recargar la página hay que volver a entrar.

let accessToken = null

export class ApiError extends Error {
  constructor(status, body) {
    super(body?.message ?? `Error ${status}`)
    this.status = status
    this.fieldErrors = body?.fieldErrors ?? null
    this.requestId = body?.requestId ?? null
  }
}

async function request(path, { method = 'GET', body } = {}) {
  const headers = {}
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  if (accessToken) headers['Authorization'] = `Bearer ${accessToken}`

  const res = await fetch(`/api${path}`, {
    method,
    headers,
    body: body === undefined ? undefined : JSON.stringify(body),
  })
  if (res.status === 204) return null
  const data = await res.json().catch(() => null)
  if (!res.ok) throw new ApiError(res.status, data)
  return data
}

export async function login(username, password) {
  const data = await request('/auth/login', { method: 'POST', body: { username, password } })
  accessToken = data.accessToken
  return data.user
}

export async function logout() {
  try {
    await request('/auth/logout', { method: 'POST' })
  } finally {
    accessToken = null
  }
}

export const getMe = () => request('/me')

// --- Incidentes (R02/R03) ---
export const listIncidents = (status) =>
  request(status ? `/incidents?status=${encodeURIComponent(status)}` : '/incidents')
export const getIncident = (id) => request(`/incidents/${encodeURIComponent(id)}`)
export const createIncident = (data) => request('/incidents', { method: 'POST', body: data })
export const assignToMe = (id) => request(`/incidents/${encodeURIComponent(id)}/assign`, { method: 'POST', body: {} })
export const changeStatus = (id, status) =>
  request(`/incidents/${encodeURIComponent(id)}/status`, { method: 'PATCH', body: { status } })
export const addComment = (id, body) =>
  request(`/incidents/${encodeURIComponent(id)}/comments`, { method: 'POST', body: { body } })
export const getUsers = () => request('/admin/users')
export const getAuditLog = () => request('/admin/audit')
