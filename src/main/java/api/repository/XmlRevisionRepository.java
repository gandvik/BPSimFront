package api.repository;

import api.entity.SimulationScenarioEntity;
import api.entity.XmlRevisionEntity;
import api.entity.XmlType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface XmlRevisionRepository extends JpaRepository<XmlRevisionEntity, UUID> {

    Optional<XmlRevisionEntity> findTopByScenarioAndXmlTypeOrderByVersionNumberDesc(
            SimulationScenarioEntity scenario,
            XmlType xmlType
    );

    List<XmlRevisionEntity> findAllByScenarioOrderByChangedAtDesc(SimulationScenarioEntity scenario);
}