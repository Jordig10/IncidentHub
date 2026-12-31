import { Badge } from '@mantine/core'
import { SEVERITY_LABEL, STATUS_LABEL } from './labels.js'

const STATUS_COLOR = { REPORTED: 'gray', TRIAGED: 'cyan', IN_INVESTIGATION: 'violet', CONTAINED: 'orange', CLOSED: 'green' }
const SEVERITY_COLOR = { LOW: 'teal', MEDIUM: 'blue', HIGH: 'orange', CRITICAL: 'red' }

export const StatusBadge = ({ status }) =>
  <Badge variant="light" color={STATUS_COLOR[status]}>{STATUS_LABEL[status]}</Badge>

export const SeverityBadge = ({ severity }) =>
  <Badge variant="dot" color={SEVERITY_COLOR[severity]}>{SEVERITY_LABEL[severity]}</Badge>
