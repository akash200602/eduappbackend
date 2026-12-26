package in.eduintern.controller;

import in.eduintern.service.ActivityLogService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class HealthAndSupportController {

    private final ActivityLogService activityLog;
    private final boolean devMode;
    private final String paymentProvider;

    public HealthAndSupportController(
            ActivityLogService activityLog,
            @Value("${app.dev-mode:true}") boolean devMode,
            @Value("${app.payment.provider:MOCK}") String paymentProvider) {
        this.activityLog = activityLog;
        this.devMode = devMode;
        this.paymentProvider = paymentProvider;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("status", "UP");
        m.put("service", "EduIntern API (Java Spring Boot)");
        m.put("timestamp", Instant.now().toString());
        m.put("devMode", devMode);
        m.put("paymentProvider", paymentProvider);
        return ResponseEntity.ok(m);
    }

    @PostMapping("/support/inquiry")
    public ResponseEntity<Map<String, Object>> submitInquiry(@RequestBody Map<String, String> body) {
        String name = body.getOrDefault("name", "").trim();
        String email = body.getOrDefault("email", "").trim();
        String message = body.getOrDefault("message", "").trim();
        if (name.isBlank() || email.isBlank() || message.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Name, email, and message are required."));
        }
        activityLog.log(null, "SUPPORT_INQUIRY", "Inquiry", email, name + ": " + message);
        return ResponseEntity.ok(Map.of(
                "message", "Thank you for contacting EduIntern Support. Your inquiry has been logged for review.",
                "receivedAt", Instant.now().toString()
        ));
    }
}
