package com.tolltrack.model;

import java.time.LocalDate;

public record AuditFilter(LocalDate from,LocalDate through,Long actorId,String action) { }
