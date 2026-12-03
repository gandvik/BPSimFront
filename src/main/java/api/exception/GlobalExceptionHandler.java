package api.exception;

import api.dto.response.ErrorResponseDto;
import engine.exception.BPSimulatorException;
import engine.exception.ModelParseException;
import engine.exception.ProcessValidationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.server.ResponseStatusException;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;

import java.time.LocalDateTime;
import java.util.NoSuchElementException;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseDto> handleGenericException(Exception exception) {
        log.error("Unexpected error occurred", exception);
        ErrorResponseDto errorResponseDto = new ErrorResponseDto(
                "Internal Server Error",
                "An unexpected error occurred. Please try again later.",
                LocalDateTime.now()
        );
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponseDto);
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<ErrorResponseDto> handleEntityNotFound(EntityNotFoundException exception) {
        log.warn("Entity not found: {}", exception.getMessage());
        var errorDto = new ErrorResponseDto(
                "Entity Not Found",
                exception.getMessage(),
                LocalDateTime.now()
        );
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorDto);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponseDto> handleResponseStatus(ResponseStatusException exception) {
        log.warn("Request rejected: {}", exception.getReason());
        var errorDto = new ErrorResponseDto(
                exception.getStatusCode().toString(),
                exception.getReason(),
                LocalDateTime.now()
        );
        return ResponseEntity.status(exception.getStatusCode()).body(errorDto);
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErrorResponseDto> handleIllegalState(IllegalStateException exception) {
        log.warn("Request cannot be completed: {}", exception.getMessage(), exception);
        var errorDto = new ErrorResponseDto(
                "Operation Failed",
                normalizeOperationalError(exception.getMessage()),
                LocalDateTime.now()
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(errorDto);
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<ErrorResponseDto> handleNoSuchElement(NoSuchElementException exception) {
        log.warn("Resource not found: {}", exception.getMessage());
        var errorDto = new ErrorResponseDto(
                "Resource Not Found",
                "The requested resource does not exist.",
                LocalDateTime.now()
        );
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorDto);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponseDto> handleNoResourceFound(NoResourceFoundException exception) {
        log.warn("Static resource not found: {}", exception.getResourcePath());
        var errorDto = new ErrorResponseDto(
                "Resource Not Found",
                "The requested path does not exist: " + exception.getResourcePath(),
                LocalDateTime.now()
        );
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorDto);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponseDto> handleValidationFailed(MethodArgumentNotValidException exception) {
        log.warn("Validation failed: {}", exception.getMessage());
        
        String detailedMessage = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> String.format("%s: %s", error.getField(), error.getDefaultMessage()))
                .reduce((a, b) -> a + "; " + b)
                .orElse("Validation failed");
        
        var errorDto = new ErrorResponseDto(
                "Validation Failed",
                detailedMessage,
                LocalDateTime.now()
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDto);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponseDto> handleBadRequest(IllegalArgumentException exception) {
        log.warn("Bad request: {}", exception.getMessage());
        var errorDto = new ErrorResponseDto(
                "Bad Request",
                exception.getMessage(),
                LocalDateTime.now()
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDto);
    }

    @ExceptionHandler(XmlProcessingException.class)
    public ResponseEntity<ErrorResponseDto> handleXmlProcessing(XmlProcessingException exception) {
        String detailedMessage = extractRelevantMessage(exception);
        log.warn("XML processing failed: {}", detailedMessage, exception);
        var errorDto = new ErrorResponseDto(
                "XML Processing Error",
                detailedMessage,
                LocalDateTime.now()
        );
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(errorDto);
    }

    @ExceptionHandler(ModelParseException.class)
    public ResponseEntity<ErrorResponseDto> handleModelParseError(ModelParseException exception) {
        log.warn("BPMN/BPSim model parse error: {}", exception.getMessage());
        var errorDto = new ErrorResponseDto(
                "Model Parse Error",
                "Failed to parse the uploaded file: " + exception.getMessage(),
                LocalDateTime.now()
        );
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(errorDto);
    }

    @ExceptionHandler(ProcessValidationException.class)
    public ResponseEntity<ErrorResponseDto> handleProcessValidationError(ProcessValidationException exception) {
        log.warn("Process validation error: {}", exception.getMessage());
        var errorDto = new ErrorResponseDto(
                "Process Validation Error",
                "The process model is invalid: " + exception.getMessage(),
                LocalDateTime.now()
        );
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(errorDto);
    }

    @ExceptionHandler(BPSimulatorException.class)
    public ResponseEntity<ErrorResponseDto> handleBPSimulatorError(BPSimulatorException exception) {
        log.error("BPSimulator error: {}", exception.getMessage(), exception);
        var errorDto = new ErrorResponseDto(
                "Simulation Error",
                "An error occurred during simulation: " + exception.getMessage(),
                LocalDateTime.now()
        );
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorDto);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponseDto> handleFileTooLarge(MaxUploadSizeExceededException exception) {
        log.warn("File upload size exceeded: {}", exception.getMessage());
        var errorDto = new ErrorResponseDto(
                "File Too Large",
                "The uploaded file exceeds the maximum allowed size (10 MB).",
                LocalDateTime.now()
        );
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).body(errorDto);
    }

    @ExceptionHandler(MultipartException.class)
    public ResponseEntity<ErrorResponseDto> handleUploadFailed(MultipartException exception) {
        log.warn("File upload failed: {}", exception.getMessage());
        var errorDto = new ErrorResponseDto(
                "Upload Failed",
                "Failed to process the uploaded file. Please ensure it's a valid BPMN/BPSim file.",
                LocalDateTime.now()
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorDto);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponseDto> handleUnsupportedMediaType(HttpMediaTypeNotSupportedException exception) {
        log.warn("Unsupported media type: {}", exception.getMessage());
        var errorDto = new ErrorResponseDto(
                "Unsupported Media Type",
                "The provided file format is not supported. Please upload .xml or .bpmn files.",
                LocalDateTime.now()
        );
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).body(errorDto);
    }

    private String normalizeOperationalError(String message) {
        if (message == null || message.isBlank()) {
            return "The requested operation could not be completed.";
        }
        if (message.contains("Unable to parse BPMN file") || message.contains("Unable to load the model")) {
            return "The BPMN model could not be parsed by the simulator. Check that the file contains runnable BPSim simulation data.";
        }
        if (message.contains("Heatmap CSV is not available")) {
            return "Heatmap data is not available yet. Run the simulation first.";
        }
        if (message.contains("Simulation result is not available")) {
            return "Simulation result is not available yet. Wait until the job is finished.";
        }
        return message;
    }

    private String extractRelevantMessage(Throwable throwable) {
        Throwable current = throwable;
        String lastMeaningfulMessage = null;
        while (current != null) {
            String message = current.getMessage();
            if (message != null && !message.isBlank()) {
                lastMeaningfulMessage = message;
            }
            current = current.getCause();
        }
        return lastMeaningfulMessage != null ? lastMeaningfulMessage : "Failed to process XML payload.";
    }
}
