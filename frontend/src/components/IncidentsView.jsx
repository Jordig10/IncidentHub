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
export default function IncidentsView({ user, startWithForm, onNew, onList }) {
  const [incidents, setIncidents] = useState([])
  const [selected, setSelected] = useState(null)
  const [warning, setWarning] = useState(null)   // aviso si el incidente se creó pero su archivo no se subió
  const [error, setError] = useState(null)

  const reload = useCallback(
    () => listIncidents().then(setIncidents).catch((e) => setError(e.message)),
    [],
  )
  useEffect(() => { reload() }, [reload])

  const canReport = user.role === 'EMPLOYEE'
  if (selected) {
    return <IncidentDetail id={selected} user={user} warning={warning} onChanged={reload} onBack={onList} />
  }
  if (startWithForm && canReport) {
    return <NewIncidentForm onCreated={(i, uploadWarning) => { setWarning(uploadWarning); setSelected(i.id) }} />
  }
  return <IncidentList title={TITLE[user.role]} incidents={incidents} error={error}
                       onSelect={setSelected} onNew={canReport ? onNew : null} />
}
