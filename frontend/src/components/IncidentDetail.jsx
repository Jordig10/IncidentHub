import { useCallback, useEffect, useState } from 'react'
import { Alert, Button, Group, Loader, Paper, SimpleGrid, Stack, Stepper, Text, Textarea, Timeline, Title } from '@mantine/core'
import { IconArrowLeft, IconUserCheck } from '@tabler/icons-react'
import * as api from '../api/client.js'
import EvidenceList from './EvidenceList.jsx'
import { SeverityBadge, StatusBadge } from './IncidentBadges.jsx'
import { NEXT_STATUS, STATUS_LABEL, formatDate } from './labels.js'

const STEPS = Object.keys(STATUS_LABEL)

/**
 * Detalle de un incidente: datos, archivos, historial y comentarios.
 * El analista puede asignárselo y cambiar el estado (CU2). Los botones dependen del perfil,
 * pero quien decide es la API: si alguien fuerza la petición, recibe 403, 404 o 409.
 */
export default function IncidentDetail({ id, user, warning, onBack, onChanged }) {
  const [incident, setIncident] = useState(null)
  const [comment, setComment] = useState('')
  const [error, setError] = useState(null)

  const load = useCallback(() => api.getIncident(id).then(setIncident).catch((e) => setError(e.message)), [id])
  useEffect(() => { load() }, [load])

  async function run(action) {
    setError(null)
    try {
      await action()
      await load()
      onChanged()
      return true
    } catch (e) {
      setError(e.message)
      return false
    }
  }

  async function submitComment(e) {
    e.preventDefault()
    if (await run(() => api.addComment(id, comment))) setComment('')
  }

  if (!incident) return error ? <Alert color="red">{error}</Alert> : <Loader aria-label="Cargando" />

  const isAnalyst = user.role === 'ANALYST'
  const assignedToMe = incident.assigneeUsername === user.username
  // El administrador solo consulta: ni comenta ni sube o descarga archivos.
  const canParticipate = user.role === 'EMPLOYEE' || isAnalyst
  // Un incidente cerrado se muestra con todos los pasos completados.
  const step = incident.status === 'CLOSED' ? STEPS.length : STEPS.indexOf(incident.status)

  return (
    <Stack className="appear">
      <div><Button variant="subtle" size="compact-sm" leftSection={<IconArrowLeft size={16} />} onClick={onBack}>Volver</Button></div>
      {warning && <Alert color="orange">{warning}</Alert>}
      {/* Todo el texto que viene del usuario se pinta como texto: React lo escapa (E3). */}
      <Group>
        <Title order={2} style={{ overflowWrap: 'anywhere' }}>#{incident.id} · {incident.title}</Title>
        <SeverityBadge severity={incident.severity} />
        <StatusBadge status={incident.status} />
      </Group>

      <Paper withBorder p="md" visibleFrom="md">
        <Stepper active={step} size="sm">
          {STEPS.map((s) => <Stepper.Step key={s} label={STATUS_LABEL[s]} />)}
        </Stepper>
      </Paper>

      {isAnalyst && (
        <Group>
          {!assignedToMe && (
            <Button leftSection={<IconUserCheck size={18} />} onClick={() => run(() => api.assignToMe(id))}>Asignármelo</Button>
          )}
          {/* Solo el analista asignado cambia el estado (la API responde 403 a cualquier otro). */}
          {assignedToMe && NEXT_STATUS[incident.status].map((s) => (
            <Button key={s} onClick={() => run(() => api.changeStatus(id, s))}>Pasar a «{STATUS_LABEL[s]}»</Button>
          ))}
        </Group>
      )}
      {error && <Alert color="red">{error}</Alert>}

      <Paper withBorder p="md">
        <SimpleGrid cols={{ base: 2, md: 4 }} mb="md">
          <Field label="Activo afectado" value={incident.affectedAsset} />
          <Field label="Reportante" value={incident.reporterUsername} />
          <Field label="Analista" value={incident.assigneeUsername ?? 'Sin asignar'} />
          <Field label="Creado" value={formatDate(incident.createdAt)} />
        </SimpleGrid>
        <Text size="sm" c="dimmed">Descripción</Text>
        <Text className="user-text">{incident.description}</Text>
      </Paper>

      <SimpleGrid cols={{ base: 1, md: 2 }}>
        <EvidenceList incidentId={id} evidences={incident.evidences} canTransfer={canParticipate}
                      onUploaded={() => { onChanged(); return load() }} />
        <Paper withBorder p="md">
          <Title order={3} size="h4" mb="md">Historial</Title>
          <Timeline active={incident.history.length} bulletSize={16} lineWidth={2}>
            {incident.history.map((h, idx) => (
              <Timeline.Item key={idx} title={`${h.fromStatus ? `${STATUS_LABEL[h.fromStatus]} → ` : ''}${STATUS_LABEL[h.toStatus]}`}>
                <Text size="sm" c="dimmed">{h.changedBy} · {formatDate(h.changedAt)}</Text>
              </Timeline.Item>
            ))}
          </Timeline>
        </Paper>
      </SimpleGrid>

      <Paper withBorder p="md">
        <Stack>
          <Title order={3} size="h4">Comentarios</Title>
          {incident.comments.length === 0 && <Text size="sm" c="dimmed">Sin comentarios.</Text>}
          <Stack component="ul" className="comments">
            {incident.comments.map((c) => (
              <li key={c.id}>
                <Text size="sm"><strong>{c.authorUsername}</strong> <Text span c="dimmed" size="sm">· {formatDate(c.createdAt)}</Text></Text>
                <Text className="user-text">{c.body}</Text>
              </li>
            ))}
          </Stack>
          {canParticipate && (
            <form onSubmit={submitComment}>
              <Stack align="flex-start">
                <Textarea w="100%" value={comment} onChange={(e) => setComment(e.target.value)} maxLength={2000}
                          minRows={2} autosize placeholder="Añadir comentario" aria-label="Comentario" required />
                <Button type="submit">Comentar</Button>
              </Stack>
            </form>
          )}
        </Stack>
      </Paper>
    </Stack>
  )
}

function Field({ label, value }) {
  return (
    <div>
      <Text size="sm" c="dimmed">{label}</Text>
      <Text className="user-text">{value}</Text>
    </div>
  )
}
