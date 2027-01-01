// Cliente de la API REST (capa de modelo/servicio del frontend).
// El token se guarda SOLO en memoria (no en localStorage) para que un script inyectado
// no pueda leerlo de forma persistente (E1). Al recargar la página hay que volver a entrar.

let accessToken = null

// Mensaje comprensible para cada código de error; si la API da un motivo concreto, se usa ese.
const STATUS_MESSAGE = {
  400: 'Revisa los datos del formulario.',
  401: 'Tu sesión no es válida o ha caducado. Vuelve a iniciar sesión.',
  403: 'Tu perfil no tiene permiso para esta acción.',
  404: 'No se ha encontrado lo que buscas.',
  409: 'La operación no es posible en el estado actual.',
  413: 'El archivo supera el máximo de 5 MB.',
  415: 'Solo se aceptan archivos PNG, JPEG o PDF.',
}

export class ApiError extends Error {
  constructor(status, body) {
    super(status === 403 || !body?.message ? (STATUS_MESSAGE[status] ?? `Error ${status}`) : body.message)
    this.status = status
    this.fieldErrors = body?.fieldErrors ?? null
    this.requestId = body?.requestId ?? null
  }
}

/** Envía la petición con el token en la cabecera (nunca en la URL) y lanza ApiError si falla. */
async function send(path, { method = 'GET', body } = {}) {
  const headers = {}
  // En un formulario con archivo, el navegador pone él mismo el Content-Type.
  const isForm = body instanceof FormData
  if (body !== undefined && !isForm) headers['Content-Type'] = 'application/json'
  if (accessToken) headers['Authorization'] = `Bearer ${accessToken}`

  const res = await fetch(`/api${path}`, {
    method,
    headers,
    body: body === undefined || isForm ? body : JSON.stringify(body),
  })
  if (!res.ok) throw new ApiError(res.status, await res.json().catch(() => null))
  return res
}

async function request(path, options) {
  const res = await send(path, options)
  return res.status === 204 ? null : res.json()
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

// --- Archivos de un incidente (R04) ---
const MAX_FILE_BYTES = 5 * 1024 * 1024

/** Avisa antes de enviar un archivo demasiado grande. El límite de verdad lo aplica la API. */
export function checkFileSize(file) {
  if (file.size > MAX_FILE_BYTES) throw new ApiError(413)
}

export async function uploadEvidence(incidentId, file) {
  checkFileSize(file)
  const form = new FormData()
  form.append('file', file)
  return request(`/incidents/${encodeURIComponent(incidentId)}/evidences`, { method: 'POST', body: form })
}

/** Pide el archivo con el token en la cabecera y hace que el navegador lo guarde. */
export async function downloadEvidence(incidentId, evidenceId) {
  const res = await send(`/incidents/${encodeURIComponent(incidentId)}/evidences/${encodeURIComponent(evidenceId)}`)
  // El nombre lo manda la API en Content-Disposition, con la extensión ya corregida.
  const name = /filename\*=UTF-8''([^;]+)/i.exec(res.headers.get('Content-Disposition') ?? '')?.[1]
  const url = URL.createObjectURL(await res.blob())
  const link = document.createElement('a')
  link.href = url
  link.download = name ? decodeURIComponent(name) : 'archivo'
  link.click()
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}

// --- Administración (R01) ---
export const getUsers = () => request('/admin/users')
export const createUser = (data) => request('/admin/users', { method: 'POST', body: data })
export const changeRole = (id, role) =>
  request(`/admin/users/${encodeURIComponent(id)}/role`, { method: 'PATCH', body: { role } })
export const getAuditLog = () => request('/admin/audit')
