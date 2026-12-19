package com.intelliassist.dto;

import java.time.Instant;
import java.util.List;

import com.intelliassist.entity.MessageRole;

public record MessageResponse(Long id, MessageRole role, String content, List<SourceReference> sources, Instant createdAt) {
}
