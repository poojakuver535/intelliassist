package com.intelliassist.entity;

/** Lifecycle of a support ticket: OPEN -> IN_PROGRESS -> RESOLVED -> CLOSED. */
public enum TicketStatus {
    OPEN,
    IN_PROGRESS,
    RESOLVED,
    CLOSED
}
