package api.mapper;


import api.dto.response.SimulationJobResponseDto;
import api.entity.SimulationJobEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface SimulationJobMapper {

    @Mapping(target = "scenarioId", source = "scenario.id")
    @Mapping(target = "jobId", source = "id")
    SimulationJobResponseDto toResponse(SimulationJobEntity entity);
}
