package api.dto;

public record UpdateModelMetadataRequestDto(
        String scenarioName,
        String processName,
        String updatedBy
) {
}