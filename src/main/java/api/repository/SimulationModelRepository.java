package api.repository;

import api.entity.ProcessDefinitionEntity;
import api.entity.SimulationScenarioEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SimulationModelRepository extends JpaRepository<SimulationScenarioEntity, UUID> {
    
    List<SimulationScenarioEntity> findAllByProcessDefinitionAndName(ProcessDefinitionEntity processDefinition, String name);

    Optional<SimulationScenarioEntity> findByNameAndProcessDefinitionName(String scenarioName, String processName);

    Optional<SimulationScenarioEntity> findById(UUID id);
}
