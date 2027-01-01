import { useState } from 'react'
import { Alert, Button, Center, Group, Paper, PasswordInput, SimpleGrid, Stack, Text, TextInput, Title } from '@mantine/core'
import { IconAlertCircle, IconFlag, IconHistory, IconSearch, IconShieldLock } from '@tabler/icons-react'
import ColorSchemeToggle from './ColorSchemeToggle.jsx'
import Logo from './Logo.jsx'

// Qué se puede hacer en la aplicación, para el panel decorado.
const FEATURES = [
  { icon: IconFlag, text: 'Reporta un incidente y adjunta archivos' },
  { icon: IconSearch, text: 'Sigue su estado hasta que se cierre' },
  { icon: IconHistory, text: 'Las acciones importantes quedan registradas' },
]

export default function LoginForm({ onLogin, error }) {
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [busy, setBusy] = useState(false)

  async function handleSubmit(e) {
    e.preventDefault()
    setBusy(true)
    try {
      await onLogin(username, password)
    } finally {
      setBusy(false)
      setPassword('')
    }
  }

  return (
    <SimpleGrid component="main" cols={{ base: 1, md: 2 }} spacing={0} mih="100vh"
                bg="light-dark(var(--mantine-color-gray-0), var(--mantine-color-dark-8))">
      <Center className="login-panel" p="xl" visibleFrom="md">
        <Stack gap="xl" maw={420} className="appear">
          <IconShieldLock size={72} stroke={1.3} />
          <Title order={2}>Los incidentes de seguridad, en un solo lugar</Title>
          {FEATURES.map(({ icon: Icon, text }) => (
            <Group key={text} wrap="nowrap"><Icon size={24} /><Text>{text}</Text></Group>
          ))}
        </Stack>
      </Center>

      <Center p="md">
        <Stack w="100%" maw={400} className="appear">
          <Group justify="space-between"><Logo /><ColorSchemeToggle /></Group>
          <Paper component="form" onSubmit={handleSubmit} withBorder shadow="sm" p="xl">
            <Stack>
              <div>
                <Title order={2} size="h3">Iniciar sesión</Title>
                <Text size="sm" c="dimmed">Entra con tu cuenta de IncidentHub</Text>
              </div>
              <TextInput label="Usuario" value={username} onChange={(e) => setUsername(e.target.value)}
                         autoComplete="username" maxLength={50} required />
              <PasswordInput label="Contraseña" value={password} onChange={(e) => setPassword(e.target.value)}
                             autoComplete="current-password" maxLength={128} required />
              {/* React escapa el texto: los mensajes del servidor nunca se interpretan como HTML (E3). */}
              {error && <Alert color="red" icon={<IconAlertCircle />}>{error}</Alert>}
              <Button type="submit" loading={busy} fullWidth>Entrar</Button>
            </Stack>
          </Paper>
        </Stack>
      </Center>
    </SimpleGrid>
  )
}
