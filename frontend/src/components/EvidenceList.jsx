import { useState } from 'react'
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

  function submit(e) {
    e.preventDefault()
    const form = e.currentTarget
    run(async () => {
      await uploadEvidence(incidentId, form.elements.file.files[0])
      form.reset()
      await onUploaded()
    })
  }

  return (
    <>
      <h3>Archivos</h3>
      {evidences.length === 0 ? <p>Sin archivos.</p> : (
        <table>
          <thead>
            <tr><th>Nombre</th><th>Tipo</th><th>Tamaño</th><th>Subido por</th><th>Fecha</th>{canTransfer && <th></th>}</tr>
          </thead>
          <tbody>
            {evidences.map((f) => (
              <tr key={f.id}>
                <td>{f.fileName}</td><td>{FILE_TYPE_LABEL[f.contentType] ?? f.contentType}</td>
                <td>{formatSize(f.sizeBytes)}</td><td>{f.uploaderUsername}</td><td>{formatDate(f.uploadedAt)}</td>
                {canTransfer && (
                  <td><button disabled={busy} onClick={() => run(() => downloadEvidence(incidentId, f.id))}>Descargar</button></td>
                )}
              </tr>
            ))}
          </tbody>
        </table>
      )}
      {canTransfer && (
        <form onSubmit={submit} className="inline-form">
          <input type="file" name="file" accept={ACCEPTED_FILES} aria-label="Archivo" required />
          <button type="submit" disabled={busy}>Subir archivo</button>
          <small>PNG, JPEG o PDF, máximo 5 MB</small>
        </form>
      )}
      {error && <p className="error" role="alert">{error}</p>}
    </>
  )
}
