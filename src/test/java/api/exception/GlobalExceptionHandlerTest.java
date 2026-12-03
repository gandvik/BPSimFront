package api.exception;

import api.dto.response.ErrorResponseDto;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void handleXmlProcessingReturnsRelevantRootCauseMessage() {
        XmlProcessingException exception = new XmlProcessingException(
                "Failed to generate BPSim XML: Failed to generate BPSim XML",
                new IllegalStateException(
                        "Failed to generate BPSim XML",
                        new IllegalArgumentException("Unsupported distribution type. Only fixed, normal, and exponential are supported. Received: Integer")
                )
        );

        ResponseEntity<ErrorResponseDto> response = handler.handleXmlProcessing(exception);

        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, response.getStatusCode());
        assertEquals("XML Processing Error", response.getBody().message());
        assertTrue(response.getBody().detailedMessage().contains("Unsupported distribution type"));
    }
}
