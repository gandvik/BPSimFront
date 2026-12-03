package api.service;

import api.dto.request.CreateSimulationJobRequestDto;
import api.dto.response.SimulationJobResponseDto;
import api.entity.SimulationJobEntity;
import api.entity.SimulationStatus;
import api.mapper.SimulationJobMapper;
import api.repository.SimulationJobRepository;
import api.repository.SimulationModelRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import jakarta.persistence.EntityNotFoundException;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ScenarioService {

    private final SimulationJobRepository jobRepository;
    private final SimulationModelRepository modelRepository;
    private final SimulationJobMapper jobMapper;


    public SimulationJobResponseDto createJob(CreateSimulationJobRequestDto requestDto) {
        var modelEntity = modelRepository
                .findById(requestDto.scenarioId())
                .orElseThrow(() -> new EntityNotFoundException("Scenario not found"));

        SimulationJobEntity jobEntity = new SimulationJobEntity(modelEntity, SimulationStatus.QUEUED);
        var savedJobEntity = jobRepository.save(jobEntity);
        return jobMapper.toResponse(savedJobEntity);
    }

    public SimulationJobResponseDto getJob(UUID id) {
        var jobEntity = jobRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Job not found"));
        return jobMapper.toResponse(jobEntity);
    }

}
