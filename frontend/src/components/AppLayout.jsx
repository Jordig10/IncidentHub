import { AppShell, Avatar, Burger, Button, Group, Modal, NavLink, Text } from '@mantine/core'
import { useDisclosure } from '@mantine/hooks'
import { IconAlertTriangle, IconHistory, IconLogout, IconPlus, IconUser, IconUsers } from '@tabler/icons-react'
import ColorSchemeToggle from './ColorSchemeToggle.jsx'
import Logo from './Logo.jsx'
import { ROLE_LABEL } from './labels.js'

// Opciones del menú. Sin "roles", la ven todos los perfiles.
const MENU = [
  { view: 'incidents', label: 'Incidentes', icon: IconAlertTriangle },
  { view: 'new', label: 'Nuevo incidente', icon: IconPlus, roles: ['EMPLOYEE'] },
  { view: 'users', label: 'Usuarios', icon: IconUsers, roles: ['ADMIN'] },
  { view: 'audit', label: 'Registro interno', icon: IconHistory, roles: ['ADMIN'] },
  { view: 'profile', label: 'Mi perfil', icon: IconUser },
]

/** Cabecera y menú lateral comunes a todas las pantallas con sesión iniciada. */
export default function AppLayout({ user, view, onNavigate, onLogout, children }) {
  const [opened, { toggle, close }] = useDisclosure()
  const [confirming, confirm] = useDisclosure()   // aviso antes de cerrar sesión
  const items = MENU.filter((item) => !item.roles || item.roles.includes(user.role))

  return (
    <AppShell header={{ height: 64 }} padding="lg"
              navbar={{ width: 240, breakpoint: 'sm', collapsed: { mobile: !opened } }}>
      <AppShell.Header px="md">
        <Group h="100%" justify="space-between" wrap="nowrap">
          <Group wrap="nowrap">
            <Burger opened={opened} onClick={toggle} hiddenFrom="sm" size="sm" aria-label="Abrir o cerrar el menú" />
            <Logo />
          </Group>
          <Group gap="sm" wrap="nowrap">
            <ColorSchemeToggle />
            <Avatar name={user.fullName} color="indigo" visibleFrom="sm" />
            <div>
              <Text size="sm" fw={600} visibleFrom="sm">{user.fullName}</Text>
              <Text size="xs" c="dimmed" visibleFrom="sm">{ROLE_LABEL[user.role] ?? user.role}</Text>
            </div>
          </Group>
        </Group>
      </AppShell.Header>

      <AppShell.Navbar p="sm">
        <AppShell.Section grow>
          {items.map(({ view: name, label, icon: Icon }) => (
            <NavLink key={name} component="button" label={label} active={view === name} mb={4}
                     leftSection={<Icon size={18} />} className="menu-item"
                     onClick={() => { onNavigate(name); close() }} />
          ))}
        </AppShell.Section>
        <Button variant="default" className="logout-button" leftSection={<IconLogout size={18} />} onClick={confirm.open}>Cerrar sesión</Button>
      </AppShell.Navbar>

      <Modal opened={confirming} onClose={confirm.close} title="¿Seguro que quieres cerrar sesión?" centered
             closeButtonProps={{ 'aria-label': 'Cerrar el aviso' }}>
        <Text size="sm">Perderás lo que hayas escrito y no hayas enviado.</Text>
        <Group justify="flex-end" mt="lg">
          <Button variant="default" onClick={confirm.close} data-autofocus>Cancelar</Button>
          <Button color="red" onClick={onLogout}>Sí, cerrar sesión</Button>
        </Group>
      </Modal>

      <AppShell.Main bg="light-dark(var(--mantine-color-gray-0), var(--mantine-color-dark-8))">{children}</AppShell.Main>
    </AppShell>
  )
}
