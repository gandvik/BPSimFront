package api.service;

import api.dto.response.ProcessStructureDto;
import api.exception.XmlProcessingException;
import engine.exception.ModelParseException;
import engine.exception.ProcessValidationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;
import parser.xml.BPMN2XmlParser;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Set;

@Service
@Slf4j
@RequiredArgsConstructor
public class BpmnImportService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(".xml", ".bpmn");

    @Value("${spring.servlet.multipart.max-file-size:5MB}")
    private DataSize maxFileSize;

    public ProcessStructureDto parseBpmnStructure(MultipartFile file) throws IOException, ModelParseException, ProcessValidationException {
        validateFileMetadata(file);

        try (InputStream inputStream = new ByteArrayInputStream(file.getBytes())) {
            log.info("Starting parsing of BPMN file: {}", file.getOriginalFilename());

            BPMN2XmlParser parser = initializeParser(inputStream);
            parser.parse();

            return buildResponseDto(file.getOriginalFilename(), parser);

        } catch (ModelParseException | ProcessValidationException e) {
            log.warn("Parsing error for file {}: {}", file.getOriginalFilename(), e.getMessage());
            throw new XmlProcessingException("Invalid BPMN structure: " + e.getMessage(), e);
        } catch (IOException e) {
            log.error("IO error while reading file {}", file.getOriginalFilename(), e);
            throw new XmlProcessingException("Failed to read uploaded file", e);
        } catch (Exception e) {
            log.error("Unexpected error during BPMN parsing", e);
            throw new XmlProcessingException("Failed to parse BPMN file due to internal error", e);
        }
    }

    private BPMN2XmlParser initializeParser(InputStream inputStream) {
        BPMN2XmlParser parser = new BPMN2XmlParser();
        parser.setInputStreams(List.of(inputStream));
        return parser;
    }

    private ProcessStructureDto buildResponseDto(String fileName, BPMN2XmlParser parser) {
        ProcessStructureDto dto = new ProcessStructureDto();
        dto.setFileName(fileName != null ? fileName : "unknown_file");
        dto.setMessage("File parsed successfully.");
        dto.setElements(parser.getAllElementsAsDto());
        return dto;
    }

    private void validateFileMetadata(MultipartFile file) {
        if (file.isEmpty()) {
            throw new XmlProcessingException("Uploaded file is empty.");
        }

        long fileSize = file.getSize();
        if (fileSize > maxFileSize.toBytes()) {
            throw new XmlProcessingException(
                    String.format("File size exceeds %d MB limit.", maxFileSize.toMegabytes())
            );
        }

        String fileName = file.getOriginalFilename();
        if (fileName == null || !hasValidExtension(fileName)) {
            throw new XmlProcessingException(
                    String.format("Unsupported file format. Allowed extensions: %s",
                            String.join(", ", ALLOWED_EXTENSIONS))
            );
        }
    }

    private boolean hasValidExtension(String fileName) {
        return ALLOWED_EXTENSIONS.stream()
                .anyMatch(ext -> fileName.toLowerCase().endsWith(ext));
    }
}
