import { useCallback, useEffect, useState } from 'react'
import { listIncidents } from '../api/client.js'
import IncidentDetail from './IncidentDetail.jsx'
import IncidentList from './IncidentList.jsx'
import NewIncidentForm from './NewIncidentForm.jsx'

const TITLE = {
  EMPLOYEE: 'Mis incidentes',
  ANALYST: 'Todos los incidentes',
  ADMIN: 'Incidentes (consulta)',
}

/** Recorrido de incidentes según el perfil: el empleado reporta y ve los suyos; el analista gestiona todos. */
export default function IncidentsView({ user }) {
  const [incidents, setIncidents] = useState([])
  const [status, setStatus] = useState('')
  const [selected, setSelected] = useState(null)
  const [error, setError] = useState(null)

  const reload = useCallback(
    () => listIncidents(status).then(setIncidents).catch((e) => setError(e.message)),
    [status],
  )
  useEffect(() => { reload() }, [reload])

  if (selected) {
    return <IncidentDetail id={selected} user={user} onBack={() => setSelected(null)} onChanged={reload} />
  }

  return (
    <>
      {user.role === 'EMPLOYEE' && <NewIncidentForm onCreated={(i) => { reload(); setSelected(i.id) }} />}
      {error && <p className="error">{error}</p>}
      <IncidentList title={TITLE[user.role]} incidents={incidents} status={status}
                    onStatusChange={setStatus} onSelect={setSelected} />
    </>
  )
}
