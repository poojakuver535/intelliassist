package com.intelliassist.entity;

/** Processing state of an uploaded PDF. Only READY documents are searchable by the AI. */
public enum DocumentStatus {
    PROCESSING,
    READY,
    FAILED
}
