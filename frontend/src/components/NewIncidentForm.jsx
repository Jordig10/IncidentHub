import { useState } from 'react'
import { Alert, Button, FileInput, List, Paper, Select, Stack, Textarea, TextInput, Title } from '@mantine/core'
import { IconPaperclip } from '@tabler/icons-react'
import { checkFileSize, createIncident, uploadEvidence } from '../api/client.js'
import { ACCEPTED_FILES, SEVERITY_LABEL } from './labels.js'

const EMPTY = { title: '', description: '', affectedAsset: '', severity: 'MEDIUM' }
const SEVERITY_OPTIONS = Object.entries(SEVERITY_LABEL).map(([value, label]) => ({ value, label }))

/** CU1: el empleado reporta un incidente, con un archivo si quiere (R04). La validación definitiva la hace la API. */
export default function NewIncidentForm({ onCreated }) {
  const [form, setForm] = useState(EMPTY)
  const [file, setFile] = useState(null)
  const [errors, setErrors] = useState(null)
  const [busy, setBusy] = useState(false)

  const set = (field) => (e) => setForm({ ...form, [field]: e.target.value })

  async function handleSubmit(e) {
    e.preventDefault()
    setBusy(true)
    setErrors(null)
    try {
      if (file) checkFileSize(file)
      const created = await createIncident(form)
      onCreated(created, file ? await uploadFile(created.id) : null)
    } catch (err) {
      setErrors(err.fieldErrors ? Object.entries(err.fieldErrors).map(([k, v]) => `${k}: ${v}`) : [err.message])
    } finally {
      setBusy(false)
    }
  }

  /** El incidente ya existe: si falla la subida, devuelve un aviso en lugar de un error. */
  async function uploadFile(incidentId) {
    try {
      await uploadEvidence(incidentId, file)
      return null
    } catch (err) {
      return `El incidente se ha creado, pero el archivo no se ha subido. Motivo: ${err.message}`
    }
  }

  return (
    <Stack maw={640} className="appear">
      <Title order={2}>Reportar incidente</Title>
      <Paper component="form" onSubmit={handleSubmit} withBorder p="lg">
        <Stack>
          <TextInput label="Título" value={form.title} onChange={set('title')} maxLength={120} required />
          <TextInput label="Activo afectado" description="Equipo, cuenta o servicio" value={form.affectedAsset}
                     onChange={set('affectedAsset')} maxLength={120} required />
          <Select label="Severidad" data={SEVERITY_OPTIONS} value={form.severity} allowDeselect={false}
                  onChange={(severity) => setForm({ ...form, severity })} />
          <Textarea label="Descripción" value={form.description} onChange={set('description')}
                    maxLength={4000} minRows={4} autosize required />
          <FileInput label="Archivo (opcional)" description="PNG, JPEG o PDF, máximo 5 MB" placeholder="Elegir archivo"
                     leftSection={<IconPaperclip size={16} />} accept={ACCEPTED_FILES}
                     value={file} onChange={setFile} clearable />
          {errors && <Alert color="red"><List size="sm">{errors.map((m) => <List.Item key={m}>{m}</List.Item>)}</List></Alert>}
          <Button type="submit" loading={busy}>Reportar</Button>
        </Stack>
      </Paper>
    </Stack>
  )
}
