package api.dto;

import api.entity.XmlType;

import java.time.LocalDateTime;
import java.util.UUID;

public record XmlRevisionResponseDto(
        UUID id,
        XmlType xmlType,
        long versionNumber,
        String changedBy,
        String changeComment,
        LocalDateTime changedAt
) {
}