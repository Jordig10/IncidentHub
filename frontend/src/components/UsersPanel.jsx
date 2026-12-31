import { useCallback, useEffect, useState } from 'react'
import { Alert, Badge, Button, Paper, PasswordInput, Select, SimpleGrid, Stack, Table, TextInput, Title } from '@mantine/core'
import { notifications } from '@mantine/notifications'
import * as api from '../api/client.js'
import { ROLE_LABEL } from './labels.js'

const ROLE_OPTIONS = Object.entries(ROLE_LABEL).map(([value, label]) => ({ value, label }))
const EMPTY_FORM = { username: '', fullName: '', password: '', role: 'EMPLOYEE' }

/** Acciones propias del Administrador (R01): crear cuentas y cambiar su rol. */
export default function UsersPanel({ currentUserId }) {
  const [users, setUsers] = useState([])
  const [form, setForm] = useState(EMPTY_FORM)
  const [error, setError] = useState(null)

  const load = useCallback(() => api.getUsers().then(setUsers).catch((err) => setError(err.message)), [])
  useEffect(() => { load() }, [load])

  async function run(action, ok) {
    setError(null)
    try {
      await action()
      notifications.show({ color: 'green', title: 'Hecho', message: ok })
      await load()
      return true
    } catch (err) {
      // Los errores de validación llegan por campo: se muestran junto al mensaje general.
      const fields = err.fieldErrors ? ` (${Object.keys(err.fieldErrors).join(', ')})` : ''
      setError(err.message + fields)
      return false
    }
  }

  async function submit(e) {
    e.preventDefault()
    // Si falla, se conservan los datos menos la contraseña.
    const created = await run(() => api.createUser(form), `Usuario ${form.username} creado`)
    setForm(created ? EMPTY_FORM : { ...form, password: '' })
  }

  const set = (field) => (e) => setForm({ ...form, [field]: e.target.value })

  return (
    <Stack className="appear">
      <Title order={2}>Usuarios</Title>
      {error && <Alert color="red">{error}</Alert>}
      <Paper component="form" onSubmit={submit} withBorder p="md">
        <Stack>
          <Title order={3} size="h4">Nuevo usuario</Title>
          <SimpleGrid cols={{ base: 1, sm: 2, lg: 4 }}>
            <TextInput label="Usuario" value={form.username} onChange={set('username')} maxLength={50} required />
            <TextInput label="Nombre completo" value={form.fullName} onChange={set('fullName')} maxLength={100} required />
            <PasswordInput label="Contraseña (mín. 12)" value={form.password} onChange={set('password')}
                           minLength={12} maxLength={72} autoComplete="new-password" required />
            <Select label="Perfil" data={ROLE_OPTIONS} value={form.role} allowDeselect={false}
                    onChange={(role) => setForm({ ...form, role })} />
          </SimpleGrid>
          <div><Button type="submit">Crear</Button></div>
        </Stack>
      </Paper>
      <Paper withBorder p="md">
        <Table.ScrollContainer minWidth={600}>
          <Table verticalSpacing="sm">
            <Table.Thead>
              <Table.Tr><Table.Th>Usuario</Table.Th><Table.Th>Nombre</Table.Th><Table.Th>Perfil</Table.Th><Table.Th>Cuenta</Table.Th></Table.Tr>
            </Table.Thead>
            <Table.Tbody>
              {users.map((u) => (
                <Table.Tr key={u.id}>
                  <Table.Td>{u.username}</Table.Td><Table.Td>{u.fullName}</Table.Td>
                  <Table.Td>
                    <Select data={ROLE_OPTIONS} value={u.role} disabled={u.id === currentUserId} allowDeselect={false}
                            aria-label={`Perfil de ${u.username}`} maw={180}
                            onChange={(role) => role !== u.role
                              && run(() => api.changeRole(u.id, role), `Rol de ${u.username} cambiado`)} />
                  </Table.Td>
                  <Table.Td><Badge variant="light" color={u.enabled ? 'green' : 'gray'}>{u.enabled ? 'Activa' : 'Inactiva'}</Badge></Table.Td>
                </Table.Tr>
              ))}
            </Table.Tbody>
          </Table>
        </Table.ScrollContainer>
      </Paper>
    </Stack>
  )
}
