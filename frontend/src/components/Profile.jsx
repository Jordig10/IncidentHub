import { useEffect, useState } from 'react'
import { Alert, Avatar, Badge, Group, List, Paper, SimpleGrid, Stack, Text, ThemeIcon, Title } from '@mantine/core'
import { IconCheck, IconX } from '@tabler/icons-react'
import { listIncidents } from '../api/client.js'
import { ROLE_LABEL } from './labels.js'

// Resumen para el usuario. Los permisos de verdad los aplica la API (tabla de permisos en docs/).
const PERMISSIONS = {
  EMPLOYEE: {
    can: ['Reportar incidentes', 'Ver y comentar los tuyos', 'Subir y descargar archivos en los tuyos'],
    cannot: ['Ver incidentes de otras personas', 'Cambiar el estado de un incidente'],
  },
  ANALYST: {
    can: ['Ver y comentar todos los incidentes', 'Asignártelos y cambiar el estado de los tuyos', 'Subir y descargar archivos'],
    cannot: ['Gestionar usuarios', 'Consultar el registro interno'],
  },
  ADMIN: {
    can: ['Crear usuarios y cambiar su perfil', 'Consultar el registro interno', 'Consultar todos los incidentes'],
    cannot: ['Comentar o cambiar incidentes', 'Subir o descargar archivos', 'Cambiar tu propio perfil'],
  },
}

// Qué incidentes son "suyos" en cada perfil. El administrador solo consulta, así que no tiene.
const MINE = {
  EMPLOYEE: { label: 'Reportados', matches: (i, user) => i.reporterUsername === user.username },
  ANALYST: { label: 'Asignados', matches: (i, user) => i.assigneeUsername === user.username },
}

/** Datos del usuario (GET /api/me), resumen de sus incidentes y qué le permite su perfil. */
export default function Profile({ user }) {
  const [incidents, setIncidents] = useState(null)
  const [error, setError] = useState(null)
  const mine = MINE[user.role]

  useEffect(() => {
    if (mine) {
      listIncidents().then((all) => setIncidents(all.filter((i) => mine.matches(i, user)))).catch((e) => setError(e.message))
    }
  }, [mine, user])

  const closed = incidents?.filter((i) => i.status === 'CLOSED').length

  return (
    <Stack className="appear" maw={760}>
      <Title order={2}>Mi perfil</Title>
      {error && <Alert color="red">{error}</Alert>}

      <Paper withBorder p="lg" className="profile-card">
        <Group>
          <Avatar name={user.fullName} color="indigo" size="lg" />
          <div>
            <Text fw={600} size="lg">{user.fullName}</Text>
            <Text size="sm" c="dimmed">{user.username}</Text>
          </div>
          <Badge variant="light" ml="auto">{ROLE_LABEL[user.role] ?? user.role}</Badge>
        </Group>
        <SimpleGrid cols={{ base: 2, sm: 4 }} mt="lg">
          <Data label="Número de cuenta" value={user.id} />
          <Data label="Cuenta" value={user.enabled ? 'Activa' : 'Inactiva'} />
        </SimpleGrid>
      </Paper>

      {mine && (
        <Paper withBorder p="lg" className="profile-card">
          <Title order={3} size="h4" mb="md">Tus incidentes</Title>
          <SimpleGrid cols={3}>
            <Data label={mine.label} value={incidents?.length ?? '…'} />
            <Data label="Abiertos" value={incidents ? incidents.length - closed : '…'} />
            <Data label="Cerrados" value={closed ?? '…'} />
          </SimpleGrid>
        </Paper>
      )}

      <Paper withBorder p="lg" className="profile-card">
        <Title order={3} size="h4" mb="md">Qué permite tu perfil</Title>
        <SimpleGrid cols={{ base: 1, sm: 2 }}>
          <Permissions title="Puedes" items={PERMISSIONS[user.role].can} color="green" icon={IconCheck} />
          <Permissions title="No puedes" items={PERMISSIONS[user.role].cannot} color="gray" icon={IconX} />
        </SimpleGrid>
      </Paper>
    </Stack>
  )
}

function Data({ label, value }) {
  return (
    <div>
      <Text size="sm" c="dimmed">{label}</Text>
      <Text fw={600}>{value}</Text>
    </div>
  )
}

function Permissions({ title, items, color, icon: Icon }) {
  return (
    <div>
      <Text fw={600} size="sm" mb="xs">{title}</Text>
      <List spacing="xs" size="sm" center
            icon={<ThemeIcon variant="light" color={color} size={20} radius="xl"><Icon size={13} /></ThemeIcon>}>
        {items.map((text) => <List.Item key={text}>{text}</List.Item>)}
      </List>
    </div>
  )
}
