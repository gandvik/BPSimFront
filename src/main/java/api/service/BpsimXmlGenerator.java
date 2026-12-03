package api.service;

import api.dto.request.FrontendSimulationConfigDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

@Service
@Slf4j
@RequiredArgsConstructor
public class BpsimXmlGenerator {

    private final BpsimXmlBuilder xmlBuilder;
    private final BpsimContentMapper contentMapper;

    /**
     * Генерирует полный BPSim XML на основе конфигурации фронтенда.
     */
    public String generateBpsimXml(FrontendSimulationConfigDto config) {
        try {
            Document doc = xmlBuilder.createBpsimDocument();
            Element root = doc.getDocumentElement();

            Element scenario = xmlBuilder.createElement(doc, "bpsim:Scenario");
            root.appendChild(scenario);

            contentMapper.populateScenario(scenario, doc, config);

            return xmlBuilder.documentToString(doc);

        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error generating BPSim XML", e);
            throw new IllegalStateException("Failed to generate BPSim XML", e);
        }
    }
}
