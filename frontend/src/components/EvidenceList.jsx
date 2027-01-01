import { useState } from 'react'
import { ActionIcon, Alert, Group, Paper, Stack, Text, ThemeIcon, Title } from '@mantine/core'
import { Dropzone } from '@mantine/dropzone'
import { notifications } from '@mantine/notifications'
import { IconDownload, IconFileTypePdf, IconPhoto, IconUpload } from '@tabler/icons-react'
import { downloadEvidence, uploadEvidence } from '../api/client.js'
import { ACCEPTED_FILES, FILE_TYPE_LABEL, formatDate, formatSize } from './labels.js'

/**
 * Archivos de un incidente (R04). Si canTransfer es false (administrador) solo se ve la lista;
 * aun así, quien decide si se puede subir o descargar es la API.
 */
export default function EvidenceList({ incidentId, evidences, canTransfer, onUploaded }) {
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)

  async function run(action) {
    setError(null)
    setBusy(true)
    try {
      await action()
    } catch (e) {
      setError(e.message)
    } finally {
      setBusy(false)
    }
  }

  const upload = ([file]) => run(async () => {
    await uploadEvidence(incidentId, file)
    notifications.show({ color: 'green', title: 'Archivo subido', message: `${file.name} se ha añadido al incidente` })
    await onUploaded()
  })

  return (
    <Paper withBorder p="md">
      <Stack gap="sm">
        <Title order={3} size="h4">Archivos</Title>
        {/* Sin filtro de tipo ni tamaño aquí: los comprueban uploadEvidence y la API, que dan el motivo. */}
        {canTransfer && (
          <Dropzone onDrop={upload} loading={busy} multiple={false} p="lg"
                    inputProps={{ 'aria-label': 'Archivo', accept: ACCEPTED_FILES }}>
            <Group justify="center" style={{ pointerEvents: 'none' }}>
              <IconUpload size={28} color="var(--mantine-primary-color-filled)" />
              <div>
                <Text>Arrastra un archivo o haz clic aquí</Text>
                <Text size="sm" c="dimmed">PNG, JPEG o PDF, máximo 5 MB</Text>
              </div>
            </Group>
          </Dropzone>
        )}
        {error && <Alert color="red">{error}</Alert>}
        {evidences.length === 0 && <Text size="sm" c="dimmed">Sin archivos.</Text>}
        {evidences.map((f) => (
          <Paper key={f.id} withBorder p="xs">
            <Group wrap="nowrap">
              <ThemeIcon variant="light" size="lg">
                {f.contentType === 'application/pdf' ? <IconFileTypePdf size={20} /> : <IconPhoto size={20} />}
              </ThemeIcon>
              <div style={{ minWidth: 0, flex: 1 }}>
                <Text size="sm" fw={500} truncate>{f.fileName}</Text>
                <Text size="xs" c="dimmed">
                  {FILE_TYPE_LABEL[f.contentType] ?? f.contentType} · {formatSize(f.sizeBytes)} · {f.uploaderUsername} · {formatDate(f.uploadedAt)}
                </Text>
              </div>
              {canTransfer && (
                <ActionIcon variant="subtle" size="lg" disabled={busy} aria-label={`Descargar ${f.fileName}`}
                            onClick={() => run(() => downloadEvidence(incidentId, f.id))}>
                  <IconDownload size={18} />
                </ActionIcon>
              )}
            </Group>
          </Paper>
        ))}
      </Stack>
    </Paper>
  )
}
