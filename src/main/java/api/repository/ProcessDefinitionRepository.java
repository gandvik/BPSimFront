package api.repository;

import api.entity.ProcessDefinitionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProcessDefinitionRepository extends JpaRepository<ProcessDefinitionEntity, UUID> {
    
    Optional<ProcessDefinitionEntity> findByName(String name);
}
