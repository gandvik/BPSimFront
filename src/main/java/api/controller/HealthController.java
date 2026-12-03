package api.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class HealthController {

    @GetMapping
    public ResponseEntity<Map<String, String>> apiInfo() {
        return ResponseEntity.ok(Map.of(
                "status", "OK",
                "health", "/api/health",
                "scenarios", "/api/scenarios",
                "simulations", "/api/simulations"
        ));
    }

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("OK");
    }
}
