// Uso: node scripts/e2e-recorridos.mjs <fichero de salida>   (Node.js 24; las peticiones pasan por el proxy de Vite)
// Recorrido de la API con los tres perfiles a través del proxy de Vite (como lo usa React).
const BASE = 'http://127.0.0.1:5173/api'
const lines = []
let fails = 0
const log = (s) => { lines.push(s); console.log(s) }

async function call(token, method, path, body) {
  const headers = {}
  if (token) headers.Authorization = `Bearer ${token}`
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  const res = await fetch(BASE + path, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) })
  const text = await res.text()
  let data = null
  try { data = JSON.parse(text) } catch { /* sin cuerpo */ }
  return { status: res.status, data }
}
async function check(who, token, method, path, body, expected, note) {
  const r = await call(token, method, path, body)
  const ok = r.status === expected
  if (!ok) fails++
  log(`${ok ? 'OK  ' : 'FALLO'} ${who.padEnd(10)} ${method.padEnd(5)} ${path.padEnd(28)} esperado ${expected} · obtenido ${r.status}  ${note}`)
  return r
}
async function login(u, p) {
  return (await call(null, 'POST', '/auth/login', { username: u, password: p })).data.accessToken
}

log(`# Evidencia hito 18 dic: recorridos y permisos en el servidor. Fecha: ${new Date().toISOString()}`)
log('# Orden: con una base recién creada (docker compose down -v && docker compose up -d), el backend y el frontend arrancados: node scripts/e2e-recorridos.mjs docs/evidencias/hito-18dic-recorridos.txt')
log('# Incidentes de partida: #1 de empleado1 (Reportado, sin asignar), #2 de empleado2 (asignado a analista1)')
log('')
await check('anónimo', null, 'GET', '/incidents', undefined, 401, 'sin token')
await check('anónimo', null, 'POST', '/auth/login', { username: 'empleado1', password: 'mala' }, 401, 'login fallido (LOGIN FAILURE)')

const e1 = await login('empleado1', 'Empleado1!')
const e2 = await login('empleado2', 'Empleado2!')
const an = await login('analista1', 'Analista1!')
const ad = await login('admin1', 'Admin1!')

log('\n## EMPLOYEE')
await check('empleado1', e1, 'POST', '/incidents', { title: 'USB encontrado', description: 'Un USB en la sala de reuniones', affectedAsset: 'Puesto 12', severity: 'LOW' }, 201, 'crea incidente')
await check('empleado1', e1, 'POST', '/incidents', { title: '', description: '', affectedAsset: '', severity: 'X' }, 400, 'datos no válidos')
await check('empleado1', e1, 'GET', '/incidents/1', undefined, 200, 'su incidente')
await check('empleado2', e2, 'GET', '/incidents/1', undefined, 403, 'incidente de otro empleado (ACCESS_DENIED)')
await check('empleado2', e2, 'POST', '/incidents/1/comments', { body: 'hola' }, 403, 'comentar en incidente ajeno')
await check('empleado2', e2, 'GET', '/incidents/999999', undefined, 404, 'incidente inexistente')
await check('empleado1', e1, 'PATCH', '/incidents/1/status', { status: 'TRIAGED' }, 403, 'un empleado no cambia estados')
await check('empleado1', e1, 'GET', '/admin/users', undefined, 403, 'zona de administración')
const list = await call(e2, 'GET', '/incidents')
log(`     empleado2  GET   /incidents                   ve ${list.data.length} incidente(s), todos suyos: ${list.data.every((i) => i.reporterUsername === 'empleado2')}`)

log('\n## ANALYST')
await check('analista1', an, 'PATCH', '/incidents/1/status', { status: 'TRIAGED' }, 403, 'no está asignado a él')
await check('analista1', an, 'POST', '/incidents/1/assign', {}, 200, 'se lo asigna')
await check('analista1', an, 'PATCH', '/incidents/1/status', { status: 'CLOSED' }, 409, 'transición no permitida REPORTED->CLOSED')
await check('analista1', an, 'PATCH', '/incidents/1/status', { status: 'TRIAGED' }, 200, 'REPORTED->TRIAGED')
await check('analista1', an, 'POST', '/incidents/1/comments', { body: 'Revisando el equipo' }, 201, 'comenta')
await check('analista1', an, 'POST', '/incidents', { title: 'x', description: 'x', affectedAsset: 'x', severity: 'LOW' }, 201, 'también puede reportar')
await check('analista1', an, 'POST', '/admin/users', { username: 'x', fullName: 'x', password: 'x', role: 'ADMIN' }, 403, 'no gestiona usuarios')

log('\n## ADMIN')
const created = await check('admin1', ad, 'POST', '/admin/users', { username: 'tecnico1', fullName: 'Técnico Uno', password: 'Contrasena-Larga-9', role: 'EMPLOYEE' }, 201, 'crea usuario')
await check('admin1', ad, 'POST', '/admin/users', { username: 'tecnico1', fullName: 'Otra', password: 'Contrasena-Larga-9', role: 'EMPLOYEE' }, 409, 'usuario repetido')
await check('admin1', ad, 'PATCH', `/admin/users/${created.data.id}/role`, { role: 'ANALYST' }, 200, 'cambia el rol a ANALYST')
const me = await call(ad, 'GET', '/me')
await check('admin1', ad, 'PATCH', `/admin/users/${me.data.id}/role`, { role: 'EMPLOYEE' }, 409, 'no puede cambiar su propio rol')
await check('admin1', ad, 'PATCH', '/incidents/1/status', { status: 'IN_INVESTIGATION' }, 403, 'no cambia estados de incidentes')
const nuevo = await login('tecnico1', 'Contrasena-Larga-9')
const meNuevo = await call(nuevo, 'GET', '/me')
log(`     tecnico1   GET   /me                          rol tras volver a entrar: ${meNuevo.data.role}`)

log('\n## Registro interno (GET /api/admin/audit, admin1)')
const audit = (await call(ad, 'GET', '/admin/audit')).data
const count = (a, o) => audit.filter((e) => e.action === a && e.outcome === o).length
for (const [a, o] of [['LOGIN', 'FAILURE'], ['INCIDENT_STATUS_CHANGE', 'SUCCESS'], ['INCIDENT_STATUS_CHANGE', 'FAILURE'], ['ACCESS_DENIED', 'DENIED'], ['USER_CREATE', 'SUCCESS'], ['USER_ROLE_CHANGE', 'SUCCESS']]) {
  log(`     ${a.padEnd(24)} ${o.padEnd(8)} ${count(a, o)} evento(s)`)
}
const text = JSON.stringify(audit)
log(`     ¿Aparece alguna contraseña o token en el registro? ${['Empleado1!', 'Contrasena-Larga-9', 'mala', e1].some((s) => text.includes(s)) ? 'SÍ (FALLO)' : 'no'}`)

log(`\nResultado: ${fails === 0 ? 'todas las respuestas coinciden con lo esperado' : fails + ' fallo(s)'}`)
await import('node:fs').then((fs) => fs.writeFileSync(process.argv[2], lines.join('\n') + '\n'))
process.exit(fails ? 1 : 0)
