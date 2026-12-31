import { useEffect, useState } from 'react'
import { Alert, Badge, Code, Paper, Stack, Table, Text, Title } from '@mantine/core'
import { getAuditLog } from '../api/client.js'
import { formatDate } from './labels.js'

const OUTCOME_COLOR = { SUCCESS: 'green', FAILURE: 'red', DENIED: 'orange' }

/** Registro interno (R07), solo para el Administrador. */
export default function AuditLog() {
  const [events, setEvents] = useState([])
  const [error, setError] = useState(null)
  useEffect(() => { getAuditLog().then(setEvents).catch((e) => setError(e.message)) }, [])

  return (
    <Stack className="appear">
      <div>
        <Title order={2}>Registro interno</Title>
        <Text size="sm" c="dimmed">Últimos eventos</Text>
      </div>
      {error && <Alert color="red">{error}</Alert>}
      <Paper withBorder p="md">
        <Table.ScrollContainer minWidth={860}>
          <Table striped>
            <Table.Thead>
              <Table.Tr>
                <Table.Th>Fecha</Table.Th><Table.Th>Acción</Table.Th><Table.Th>Resultado</Table.Th><Table.Th>Actor</Table.Th>
                <Table.Th>Recurso</Table.Th><Table.Th>Detalle</Table.Th><Table.Th>Petición</Table.Th>
              </Table.Tr>
            </Table.Thead>
            <Table.Tbody>
              {events.map((e) => (
                <Table.Tr key={e.id}>
                  <Table.Td>{formatDate(e.occurredAt)}</Table.Td><Table.Td>{e.action}</Table.Td>
                  <Table.Td><Badge variant="light" color={OUTCOME_COLOR[e.outcome]}>{e.outcome}</Badge></Table.Td>
                  <Table.Td>{e.actorId ?? '-'}</Table.Td>
                  <Table.Td>{e.resourceType ? `${e.resourceType} ${e.resourceId?.slice(0, 8) ?? ''}` : '-'}</Table.Td>
                  <Table.Td>{e.detail ?? ''}</Table.Td><Table.Td><Code>{e.requestId.slice(0, 8)}</Code></Table.Td>
                </Table.Tr>
              ))}
            </Table.Tbody>
          </Table>
        </Table.ScrollContainer>
      </Paper>
    </Stack>
  )
}
