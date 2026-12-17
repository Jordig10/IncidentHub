// Textos de la interfaz para los valores que devuelve la API.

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

export const formatDate = (iso) => (iso ? new Date(iso).toLocaleString() : '')
