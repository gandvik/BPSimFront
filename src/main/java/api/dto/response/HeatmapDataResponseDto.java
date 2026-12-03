package api.dto.response;

public record HeatmapDataResponseDto(
        String jobId,
        String scenarioId,
        String bpmnXml,
        String csv,
        String csvFileName
) {
}
