package com.tolltrack.model;

import java.time.LocalDateTime;

public record AuditEntry(long auditId,LocalDateTime occurredAt,Long actorId,String actorName,String action,String targetEntity,String details) { }
