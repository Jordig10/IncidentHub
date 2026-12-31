import { flushSync } from 'react-dom'
import { ActionIcon, useComputedColorScheme, useMantineColorScheme } from '@mantine/core'
import { IconMoon, IconSun } from '@tabler/icons-react'

/** Botón para cambiar entre modo claro y oscuro. El navegador recuerda la elección. */
export default function ColorSchemeToggle() {
  const { setColorScheme } = useMantineColorScheme()
  const isDark = useComputedColorScheme('light') === 'dark'

  /** El modo nuevo se extiende en círculo desde el botón. Si el navegador no puede, cambia sin animación. */
  function toggle(e) {
    const change = () => setColorScheme(isDark ? 'light' : 'dark')
    if (!document.startViewTransition || window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
      change()
      return
    }
    const button = e.currentTarget.getBoundingClientRect()
    const root = document.documentElement
    root.style.setProperty('--toggle-x', `${button.left + button.width / 2}px`)
    root.style.setProperty('--toggle-y', `${button.top + button.height / 2}px`)
    document.startViewTransition(() => flushSync(change))
  }

  return (
    <ActionIcon variant="default" size="lg" className="scheme-toggle" onClick={toggle}
                aria-label={isDark ? 'Cambiar a modo claro' : 'Cambiar a modo oscuro'}>
      {isDark ? <IconSun size={18} /> : <IconMoon size={18} />}
    </ActionIcon>
  )
}
