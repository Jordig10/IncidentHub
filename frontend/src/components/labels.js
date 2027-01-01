// Textos de la interfaz para los valores que devuelve la API.

export const ROLE_LABEL = {
  EMPLOYEE: 'Empleado',
  ANALYST: 'Analista',
  ADMIN: 'Administrador',
}

export const STATUS_LABEL = {
  REPORTED: 'Reportado',
  TRIAGED: 'Triado',
  IN_INVESTIGATION: 'En investigación',
  CONTAINED: 'Contenido',
  CLOSED: 'Cerrado',
}

export const SEVERITY_LABEL = {
  LOW: 'Baja',
  MEDIUM: 'Media',
  HIGH: 'Alta',
  CRITICAL: 'Crítica',
}

// Solo para mostrar los botones adecuados. Quien decide si la transición es válida es la API (409 si no).
export const NEXT_STATUS = {
  REPORTED: ['TRIAGED'],
  TRIAGED: ['IN_INVESTIGATION'],
  IN_INVESTIGATION: ['CONTAINED'],
  CONTAINED: ['CLOSED'],
  CLOSED: ['IN_INVESTIGATION'],
}

export const FILE_TYPE_LABEL = {
  'image/png': 'PNG',
  'image/jpeg': 'JPEG',
  'application/pdf': 'PDF',
}

// Lo que propone el selector de archivos. El tipo real lo comprueba la API.
export const ACCEPTED_FILES = '.png,.jpg,.jpeg,.pdf'

export const formatSize = (bytes) =>
  bytes < 1024 ? `${bytes} B` : bytes < 1024 * 1024 ? `${(bytes / 1024).toFixed(1)} KB` : `${(bytes / 1024 / 1024).toFixed(1)} MB`

export const formatDate = (iso) => (iso ? new Date(iso).toLocaleString() : '')
