import { useRef, useState } from 'react'
import { Alert, Anchor, Button, Group, Paper, Select, SimpleGrid, Stack, Table, Text, TextInput, ThemeIcon, Title } from '@mantine/core'
import { IconCircleCheck, IconEyeSearch, IconInbox, IconPlus, IconSearch, IconUserQuestion } from '@tabler/icons-react'
import { SeverityBadge, StatusBadge } from './IncidentBadges.jsx'
import { STATUS_LABEL, formatDate } from './labels.js'

const STATUS_OPTIONS = Object.entries(STATUS_LABEL).map(([value, label]) => ({ value, label }))

// Tarjetas de resumen: qué incidentes cuenta cada una. Al pulsarla, la lista muestra solo esos.
const SUMMARY = [
  { label: 'Abiertos', icon: IconInbox, color: 'indigo', counts: (i) => i.status !== 'CLOSED' },
  { label: 'Sin asignar', icon: IconUserQuestion, color: 'orange', counts: (i) => !i.assigneeUsername },
  { label: 'En investigación', icon: IconEyeSearch, color: 'violet', counts: (i) => i.status === 'IN_INVESTIGATION' },
  { label: 'Cerrados', icon: IconCircleCheck, color: 'green', counts: (i) => i.status === 'CLOSED' },
]

/** Listado de incidentes (R03). Lo que llega ya viene filtrado por la API según el perfil. */
export default function IncidentList({ incidents, error, onSelect, onNew, title }) {
  const [search, setSearch] = useState('')
  const [status, setStatus] = useState(null)
  const statusInput = useRef(null)
  const [card, setCard] = useState(null)   // tarjeta pulsada, o null si no hay ninguna

  const text = search.trim().toLowerCase()
  const visible = incidents.filter((i) => (!status || i.status === status)
    && (!card || card.counts(i))
    && (!text || i.title.toLowerCase().includes(text) || String(i.id) === text))

  return (
    <Stack className="appear">
      <Group justify="space-between">
        <Title order={2}>{title}</Title>
        {onNew && <Button leftSection={<IconPlus size={18} />} onClick={onNew}>Reportar incidente</Button>}
      </Group>
      {error && <Alert color="red">{error}</Alert>}

      <SimpleGrid cols={{ base: 2, md: 4 }}>
        {SUMMARY.map((item) => {
          const { label, icon: Icon, color, counts } = item
          return (
            <Paper key={label} component="button" type="button" withBorder p="md" ta="left" className="summary-card"
                   aria-pressed={card === item} onClick={() => setCard(card === item ? null : item)}>
              <Group justify="space-between" wrap="nowrap">
                <div>
                  <Text size="sm" c="dimmed">{label}</Text>
                  <Text size="xl" fw={700}>{incidents.filter(counts).length}</Text>
                </div>
                <ThemeIcon variant="light" color={color} size="xl"><Icon size={22} /></ThemeIcon>
              </Group>
            </Paper>
          )
        })}
      </SimpleGrid>

      {/* Al cambiar de tarjeta cambia la key: el bloque se crea de nuevo y repite la animación de entrada. */}
      <Paper key={card?.label ?? 'todos'} withBorder p="md">
        <Group mb="md">
          <TextInput placeholder="Buscar por título o número" aria-label="Buscar incidente" w={280}
                     leftSection={<IconSearch size={16} />} value={search} onChange={(e) => setSearch(e.target.value)} />
          <Select placeholder="Todos los estados" aria-label="Filtrar por estado" data={STATUS_OPTIONS}
                  ref={statusInput} value={status} onChange={setStatus} clearable
                  // Al quitar el filtro con la cruz, el campo deja de estar seleccionado y pierde el borde azul.
                  onClear={() => statusInput.current?.blur()} />
        </Group>
        {visible.length === 0 ? <Text c="dimmed">No hay incidentes.</Text> : (
          <Table.ScrollContainer minWidth={760}>
            {/* El margen lateral deja sitio para que la fila crezca sin que salga una barra de desplazamiento. */}
            <Table highlightOnHover verticalSpacing="sm" mx="xs" w="calc(100% - 2 * var(--mantine-spacing-xs))">
              <Table.Thead>
                <Table.Tr>
                  <Table.Th>#</Table.Th><Table.Th>Título</Table.Th><Table.Th>Severidad</Table.Th><Table.Th>Estado</Table.Th>
                  <Table.Th>Reportante</Table.Th><Table.Th>Analista</Table.Th><Table.Th>Actualizado</Table.Th>
                </Table.Tr>
              </Table.Thead>
              <Table.Tbody>
                {visible.map((i) => (
                  <Table.Tr key={i.id} className="incident-row" onClick={() => onSelect(i.id)}>
                    <Table.Td>{i.id}</Table.Td>
                    {/* El título es un botón para poder abrir el incidente también con el teclado. */}
                    <Table.Td><Anchor component="button" type="button" c="inherit" ta="left" underline="never">{i.title}</Anchor></Table.Td>
                    <Table.Td><SeverityBadge severity={i.severity} /></Table.Td>
                    <Table.Td><StatusBadge status={i.status} /></Table.Td>
                    <Table.Td>{i.reporterUsername}</Table.Td><Table.Td>{i.assigneeUsername ?? '-'}</Table.Td>
                    <Table.Td c="dimmed">{formatDate(i.updatedAt)}</Table.Td>
                  </Table.Tr>
                ))}
              </Table.Tbody>
            </Table>
          </Table.ScrollContainer>
        )}
      </Paper>
    </Stack>
  )
}
