import { Group, ThemeIcon, Title } from '@mantine/core'
import { IconShieldLock } from '@tabler/icons-react'

export default function Logo() {
  return (
    <Group gap="sm" wrap="nowrap">
      <ThemeIcon size="lg"><IconShieldLock size={22} /></ThemeIcon>
      <Title order={1} size="h3">IncidentHub</Title>
    </Group>
  )
}
