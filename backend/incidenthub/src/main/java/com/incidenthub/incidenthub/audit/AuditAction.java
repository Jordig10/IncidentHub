package com.incidenthub.incidenthub.audit;

/** Lista cerrada de acciones del registro interno (ver docs/bases-de-datos.md). */
public enum AuditAction {
    LOGIN,
    LOGOUT,
    ACCESS_DENIED,
    USER_CREATE,
    USER_ROLE_CHANGE,
    INCIDENT_CREATE,
    INCIDENT_ASSIGN,
    INCIDENT_STATUS_CHANGE,
    EVIDENCE_UPLOAD,
    EVIDENCE_DOWNLOAD
}
