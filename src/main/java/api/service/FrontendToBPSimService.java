package api.service;

import api.dto.UpdateXmlRequestDto;
import api.dto.request.FrontendSimulationConfigDto;
import api.dto.response.SimulationModelResponseDto;
import api.entity.SimulationScenarioEntity;
import api.exception.XmlProcessingException;
import api.repository.SimulationModelRepository;
import engine.exception.ModelParseException;
import engine.exception.ProcessValidationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import parser.xml.BPMN2XmlParser;

import java.io.ByteArrayInputStream;
import java.util.Optional;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class FrontendToBPSimService {

    private final ModelService modelService;
    private final SimulationModelRepository modelRepository;
    private final XmlSplitterService xmlSplitterService;
    private final BpsimXmlGenerator bpsimXmlGenerator;
    private final BpsimModelSanitizerService bpsimModelSanitizerService;

    @Transactional
    public SimulationModelResponseDto saveSimulationData(FrontendSimulationConfigDto config) {
        String processName = resolveProcessName(config);
        String scenarioName = resolveScenarioName(config);
        boolean hasEmbeddedBpsimInUploadedXml = config.getBpmnXml() != null
                && !config.getBpmnXml().isBlank()
                && bpsimModelSanitizerService.containsEmbeddedBpsim(config.getBpmnXml());

        if (hasEmbeddedBpsimInUploadedXml) {
            log.info("Uploaded BPMN already contains embedded BPSim, creating a fresh scenario [{}]/[{}]", processName, scenarioName);
            return createNewScenarioWithAllFields(config, processName, scenarioName);
        }

        Optional<SimulationScenarioEntity> existing = modelRepository
                .findByNameAndProcessDefinitionName(scenarioName, processName);

        if (existing.isPresent()) {
            log.info("Scenario exists [{}]/[{}], updating BPSim", processName, scenarioName);
            return updateOnlyBpsimXml(existing.get().getId(), config);
        } else {
            log.info("Scenario not found [{}]/[{}], creating new", processName, scenarioName);
            return createNewScenarioWithAllFields(config, processName, scenarioName);
        }
    }

    @Transactional
    public SimulationModelResponseDto updateScenarioConfiguration(UUID scenarioId, FrontendSimulationConfigDto config) {
        log.info("Explicit update for scenario ID: {}", scenarioId);
        return updateOnlyBpsimXml(scenarioId, config);
    }

    private SimulationModelResponseDto createNewScenarioWithAllFields(FrontendSimulationConfigDto config, String pName, String sName) {
        String fullXml = config.getBpmnXml();
        if (fullXml == null || fullXml.isBlank()) {
            throw new IllegalArgumentException("BPMN XML is required for creation");
        }
        validateEmbeddedBpsimIfPresent(fullXml);

        String plainBpmn = xmlSplitterService.extractBpmnFromCombinedXml(fullXml);
        String embeddedBpsim = bpsimModelSanitizerService.extractBpsimXml(fullXml);

        try {
            xmlSplitterService.extractBpmnFromCombinedXml(fullXml);
        } catch (XmlProcessingException e) {
            throw new IllegalArgumentException("Invalid BPMN structure: " + e.getMessage(), e);
        }

        // For newly uploaded BPMN files that already contain embedded BPSim,
        // keep the original simulation payload as the source of truth.
        // Rebuilding BPSim from hydrated frontend state on the very first save/run
        // can change the XML structure enough to break runner compatibility.
        String bpsimXml = firstNonBlank(embeddedBpsim, convertToBPSimXml(config));

        return modelService.createModel(new api.dto.request.CreateSimulationModelRequestDto(
                pName, plainBpmn, bpsimXml, sName
        ));
    }

    private SimulationModelResponseDto updateOnlyBpsimXml(UUID id, FrontendSimulationConfigDto config) {
        String bpsimXml = convertToBPSimXml(config);
        modelService.updateBpsimXml(id, new UpdateXmlRequestDto(bpsimXml), "system");
        if (config.getBpmnXml() != null && !config.getBpmnXml().isBlank()) {
            try {
                String plainBpmn = xmlSplitterService.extractBpmnFromCombinedXml(config.getBpmnXml());
                modelService.updateBpmnXml(id, new UpdateXmlRequestDto(plainBpmn), "system");
            } catch (XmlProcessingException e) {
                throw new IllegalArgumentException("Invalid BPMN structure: " + e.getMessage(), e);
            }
        }
        return modelService.getModel(id);
    }

    private boolean hasStructuralOverrides(FrontendSimulationConfigDto config) {
        return config != null && (
                (config.getTasks() != null && !config.getTasks().isEmpty())
                        || (config.getResources() != null && !config.getResources().isEmpty())
                        || (config.getGateways() != null && !config.getGateways().isEmpty())
                        || (config.getCalendars() != null && !config.getCalendars().isEmpty())
        );
    }

    private String firstNonBlank(String first, String second) {
        if (first != null && !first.isBlank()) {
            return first;
        }
        return second;
    }

    private String convertToBPSimXml(FrontendSimulationConfigDto config) {
        try {
            return bpsimXmlGenerator.generateBpsimXml(config);
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            log.error("BPSim generation failed", e);
            throw new XmlProcessingException("Failed to generate BPSim XML: " + e.getMessage(), e);
        }
    }

    public FrontendSimulationConfigDto getScenarioConfig(UUID id) {
        SimulationScenarioEntity s = modelRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Scenario not found: " + id));

        FrontendSimulationConfigDto dto = new FrontendSimulationConfigDto();
        dto.setScenarioName(s.getName());
        dto.setProcessName(s.getProcessDefinition().getName());
        dto.setBpmnXml(s.getProcessDefinition().getBpmnXml());
        return dto;
    }

    private String resolveProcessName(FrontendSimulationConfigDto c) {
        return c.getProcessName() != null ? c.getProcessName() :
                (c.getFileName() != null ? c.getFileName() : "Unnamed Process");
    }

    private String resolveScenarioName(FrontendSimulationConfigDto c) {
        return c.getScenarioName() != null ? c.getScenarioName() : "Default Scenario";
    }

    public String getCombinedXml(UUID id) {
        return modelService.getCombinedXml(id);
    }

    private void validateEmbeddedBpsimIfPresent(String xml) {
        if (xml == null || xml.isBlank() || !bpsimModelSanitizerService.containsEmbeddedBpsim(xml)) {
            return;
        }

        BPMN2XmlParser parser = new BPMN2XmlParser();
        parser.setInputStreams(java.util.List.of(new ByteArrayInputStream(xml.getBytes(java.nio.charset.StandardCharsets.UTF_8))));
        try {
            parser.parse();
        } catch (ModelParseException | ProcessValidationException exception) {
            throw new IllegalArgumentException("Invalid BPMN/BPSim model: " + exception.getMessage(), exception);
        }
    }
}
