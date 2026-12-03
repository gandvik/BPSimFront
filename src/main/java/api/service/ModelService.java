package api.service;

import api.dto.PatchBpsimParameterRequestDto;
import api.dto.UpdateModelMetadataRequestDto;
import api.dto.UpdateXmlRequestDto;
import api.dto.XmlContentResponseDto;
import api.dto.XmlRevisionResponseDto;
import api.dto.request.CreateSimulationModelRequestDto;
import api.dto.response.SimulationModelResponseDto;
import api.entity.ProcessDefinitionEntity;
import api.entity.SimulationJobEntity;
import api.entity.SimulationScenarioEntity;
import api.entity.SimulationStatus;
import api.entity.XmlRevisionEntity;
import api.entity.XmlType;
import api.exception.XmlProcessingException;
import api.repository.ProcessDefinitionRepository;
import api.repository.SimulationJobRepository;
import api.repository.SimulationModelRepository;
import api.repository.XmlRevisionRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jdom2.Document;
import org.jdom2.Element;
import org.jdom2.JDOMException;
import org.jdom2.input.SAXBuilder;
import org.jdom2.output.Format;
import org.jdom2.output.XMLOutputter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class ModelService {

    private final SimulationModelRepository modelRepository;
    private final ProcessDefinitionRepository processRepository;
    private final XmlRevisionRepository revisionRepository;
    private final SimulationJobRepository jobRepository;
    private final BpsimModelSanitizerService bpsimModelSanitizerService;
    private final XmlSplitterService xmlSplitterService;

    @Transactional
    public SimulationModelResponseDto createModel(CreateSimulationModelRequestDto requestDto) {
        log.info("Creating new model: {} / {}", requestDto.processName(), requestDto.scenarioName());

        ProcessDefinitionEntity process = new ProcessDefinitionEntity();
        process.setName(requestDto.processName());
        process.setBpmnXml(requestDto.bpmnXml());
        process.setUpdatedBy("system");
        ProcessDefinitionEntity savedProcess = processRepository.save(process);

        SimulationScenarioEntity scenario = new SimulationScenarioEntity();
        scenario.setName(requestDto.scenarioName());
        scenario.setBpsimXml(requestDto.bpsimXml());
        scenario.setProcessDefinition(savedProcess);
        scenario.setCreatedAt(LocalDateTime.now());
        scenario.setUpdatedBy("system");
        SimulationScenarioEntity savedScenario = modelRepository.save(scenario);

        SimulationJobEntity job = new SimulationJobEntity(savedScenario, SimulationStatus.QUEUED);
        jobRepository.save(job);
        log.info("Created initial job [{}] for scenario [{}]", job.getId(), savedScenario.getId());

        return toResponse(savedScenario);
    }

    public SimulationModelResponseDto getModel(UUID id) {
        return toResponse(getScenarioEntity(id));
    }

    @Transactional
    public SimulationModelResponseDto patchModelMetadata(UUID id, UpdateModelMetadataRequestDto requestDto) {
        SimulationScenarioEntity scenario = getScenarioEntity(id);
        ProcessDefinitionEntity process = scenario.getProcessDefinition();

        boolean changed = false;
        if (hasText(requestDto.scenarioName())) {
            scenario.setName(requestDto.scenarioName().trim());
            changed = true;
        }
        if (hasText(requestDto.processName())) {
            process.setName(requestDto.processName().trim());
            changed = true;
        }
        if (hasText(requestDto.updatedBy())) {
            String actor = normalizeActor(requestDto.updatedBy());
            scenario.setUpdatedBy(actor);
            process.setUpdatedBy(actor);
            changed = true;
        }

        if (changed) {
            processRepository.save(process);
            modelRepository.save(scenario);
        }
        return toResponse(scenario);
    }

    public XmlContentResponseDto getBpmnXml(UUID id) {
        SimulationScenarioEntity scenario = getScenarioEntity(id);
        return new XmlContentResponseDto(scenario.getProcessDefinition().getBpmnXml());
    }

    @Transactional
    public XmlContentResponseDto updateBpmnXml(UUID id, UpdateXmlRequestDto requestDto, String actor) {
        SimulationScenarioEntity scenario = getScenarioEntity(id);
        ProcessDefinitionEntity process = scenario.getProcessDefinition();

        process.setBpmnXml(requestDto.xml());
        processRepository.save(process);

        createRevision(scenario, XmlType.BPMN, requestDto.xml(), normalizeActor(actor), "BPMN XML updated");
        return new XmlContentResponseDto(requestDto.xml());
    }

    public XmlContentResponseDto getBpsimXml(UUID id) {
        return new XmlContentResponseDto(getScenarioEntity(id).getBpsimXml());
    }

    @Transactional
    public XmlContentResponseDto updateBpsimXml(UUID id, UpdateXmlRequestDto requestDto, String actor) {
        SimulationScenarioEntity scenario = getScenarioEntity(id);
        scenario.setBpsimXml(requestDto.xml());
        scenario.setUpdatedBy(normalizeActor(actor));
        modelRepository.save(scenario);

        createRevision(scenario, XmlType.BPSIM, requestDto.xml(), normalizeActor(actor), "BPSIM XML updated");
        return new XmlContentResponseDto(requestDto.xml());
    }

    @Transactional(readOnly = true)
    public String getCombinedXml(UUID id) {
        SimulationScenarioEntity scenario = getScenarioEntity(id);
        return getCombinedXml(scenario);
    }

    public String getRunnableXml(UUID id) {
        return bpsimModelSanitizerService.sanitizeCombinedXml(getCombinedXml(id));
    }

    private String getCombinedXml(SimulationScenarioEntity scenario) {
        String bpmnXml = scenario.getProcessDefinition().getBpmnXml();
        String bpsimXml = scenario.getBpsimXml();

        if (bpmnXml == null || bpmnXml.isBlank()) throw new XmlProcessingException("BPMN XML missing for " + scenario.getId());
        if (containsEmbeddedSimulationData(bpmnXml)) {
            return bpsimModelSanitizerService.sanitizeCombinedXml(bpmnXml);
        }
        if (bpsimXml == null || bpsimXml.isBlank()) throw new XmlProcessingException("BPSim XML missing for " + scenario.getId());

        try {
            SAXBuilder builder = new SAXBuilder();
            builder.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);

            Document bpmnDoc = builder.build(new StringReader(bpmnXml));
            Document bpsimDoc = builder.build(new StringReader(bpsimXml));

            Element bpsimRoot = bpsimDoc.getRootElement().detach();
            bpsimRoot.setNamespace(org.jdom2.Namespace.getNamespace("bpsim", "http://www.bpsim.org/schemas/1.0"));

            bpmnDoc.getRootElement().addContent(bpsimRoot);

            return new XMLOutputter(Format.getPrettyFormat()).outputString(bpmnDoc);
        } catch (Exception e) {
            throw new XmlProcessingException("Failed to combine XML: " + e.getMessage(), e);
        }
    }

    @Transactional
    public XmlContentResponseDto patchBpsimParameter(UUID id, PatchBpsimParameterRequestDto requestDto) {
        SimulationScenarioEntity scenario = getScenarioEntity(id);
        String currentXml = scenario.getBpsimXml();

        String patchedXml = updateBpsimParameterXml(currentXml, requestDto.elementId(), requestDto.parameterName(), requestDto.parameterValue());

        scenario.setBpsimXml(patchedXml);
        String actor = normalizeActor(requestDto.updatedBy());
        scenario.setUpdatedBy(actor);
        modelRepository.save(scenario);

        createRevision(scenario, XmlType.BPSIM, patchedXml, actor,
                hasText(requestDto.comment()) ? requestDto.comment().trim() : "BPSIM parameter patched");

        return new XmlContentResponseDto(patchedXml);
    }

    public List<XmlRevisionResponseDto> getRevisionHistory(UUID id) {
        SimulationScenarioEntity scenario = getScenarioEntity(id);
        return revisionRepository.findAllByScenarioOrderByChangedAtDesc(scenario).stream()
                .map(r -> new XmlRevisionResponseDto(r.getId(), r.getXmlType(), r.getVersionNumber(), r.getChangedBy(), r.getChangeComment(), r.getChangedAt()))
                .toList();
    }

    private String updateBpsimParameterXml(String xml, String elementId, String paramName, String paramValue) {
        try {
            SAXBuilder builder = new SAXBuilder();
            builder.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true); // XXE Protection
            Document doc = builder.build(new StringReader(xml));

            Element target = findElementById(doc.getRootElement(), elementId);
            if (target == null) throw new EntityNotFoundException("Element not found: " + elementId);

            Element paramEl = findChildByLocalName(target, paramName);
            if (paramEl == null) {
                paramEl = new Element(paramName, target.getNamespace());
                target.addContent(paramEl);
            }
            paramEl.setText(paramValue);

            return new XMLOutputter(Format.getPrettyFormat()).outputString(doc);
        } catch (JDOMException | IOException e) {
            throw new IllegalArgumentException("Invalid BPSim XML structure", e);
        }
    }

    private Element findElementById(Element current, String id) {
        if (current == null) return null;
        if (id.equals(current.getAttributeValue("id"))) return current;
        for (Element child : current.getChildren()) {
            Element found = findElementById(child, id);
            if (found != null) return found;
        }
        return null;
    }

    private Element findChildByLocalName(Element parent, String name) {
        for (Element child : parent.getChildren()) {
            if (name.equals(child.getName())) return child;
        }
        return null;
    }

    private void createRevision(SimulationScenarioEntity scenario, XmlType type, String xml, String actor, String comment) {
        long nextVer = revisionRepository.findTopByScenarioAndXmlTypeOrderByVersionNumberDesc(scenario, type)
                .map(r -> r.getVersionNumber() + 1).orElse(1L);

        XmlRevisionEntity rev = new XmlRevisionEntity();
        rev.setScenario(scenario);
        rev.setXmlType(type);
        rev.setVersionNumber(nextVer);
        rev.setXmlSnapshot(xml);
        rev.setChangedBy(actor);
        rev.setChangeComment(comment);
        revisionRepository.save(rev);
    }

    private SimulationScenarioEntity getScenarioEntity(UUID id) {
        return modelRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Scenario not found: " + id));
    }

    private SimulationModelResponseDto toResponse(SimulationScenarioEntity s) {
        return new SimulationModelResponseDto(s.getId(), s.getProcessDefinition().getId(), s.getName(), s.getProcessDefinition().getName(), s.getCreatedAt());
    }

    private String normalizeActor(String actor) {
        return (actor == null || actor.isBlank()) ? "system" : actor.trim();
    }

    private boolean hasText(String val) {
        return val != null && !val.isBlank();
    }

    public SimulationModelResponseDto createModelFromBpmnFile(MultipartFile file, String scenarioName) throws IOException {
        String bpmnXml = new String(file.getBytes(), StandardCharsets.UTF_8);
        String fName = file.getOriginalFilename() != null ? file.getOriginalFilename().replaceFirst("[.][^.]+$", "") : "uploaded";
        String sName = (scenarioName != null && !scenarioName.isBlank()) ? scenarioName : fName + "-scenario";
        boolean embeddedSimulationData = containsEmbeddedSimulationData(bpmnXml);
        String extractedBpsim = embeddedSimulationData ? bpsimModelSanitizerService.extractBpsimXml(bpmnXml) : null;
        String bpsimXml = extractedBpsim != null && !extractedBpsim.isBlank()
                ? extractedBpsim
                : "<bpsim:BPSimData xmlns:bpsim=\"http://www.bpsim.org/schemas/1.0\"/>";
        String runnableBpmn = embeddedSimulationData
                ? xmlSplitterService.extractBpmnFromCombinedXml(bpmnXml)
                : bpmnXml;

        return createModel(new CreateSimulationModelRequestDto(fName, runnableBpmn, bpsimXml, sName));
    }

    private boolean containsEmbeddedSimulationData(String xml) {
        if (xml == null || xml.isBlank()) {
            return false;
        }
        try {
            SAXBuilder builder = new SAXBuilder();
            builder.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            Document document = builder.build(new StringReader(xml));
            Element root = document.getRootElement();
            return hasDescendant(root, "Scenario") || hasDescendant(root, "BPSimData");
        } catch (Exception ignored) {
            return false;
        }
    }

    private boolean hasDescendant(Element element, String localName) {
        if (element == null) {
            return false;
        }
        if (localName.equals(element.getName())) {
            return true;
        }
        for (Element child : element.getChildren()) {
            if (hasDescendant(child, localName)) {
                return true;
            }
        }
        return false;
    }
}
