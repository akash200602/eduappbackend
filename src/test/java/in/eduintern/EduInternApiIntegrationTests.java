package in.eduintern;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import in.eduintern.model.Course;
import in.eduintern.repository.CourseRepository;
import in.eduintern.service.PaymentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EduInternApiIntegrationTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private CourseRepository courseRepo;
    @Autowired private PaymentService paymentService;

    @Test
    void healthAndPublicCoursesWork() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/api/courses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(6));
    }

    @Test
    void publicCertificateVerificationWorks() throws Exception {
        mockMvc.perform(get("/api/certificates/verify/EDU-2026-DEMO0001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.certificate.studentName").value("Aarav Sharma"));

        mockMvc.perform(get("/api/certificates/verify/EDU-DOES-NOT-EXIST"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.valid").value(false));
    }

    @Test
    void rbacBlocksStudentFromAdminDashboard() throws Exception {
        String studentToken = login("/api/auth/login-student", "aarav.student@visc.edu.in", "Student@1234");
        mockMvc.perform(get("/api/admin/dashboard").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        String adminToken = login("/api/auth/login-admin", "admin@eduintern.in", "Admin@1234");
        mockMvc.perform(get("/api/admin/dashboard").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scope").value("SYSTEM"))
                .andExpect(jsonPath("$.totalCourses").value(6));
    }

    @Test
    void paymentRejectsForgedSignatureAndAcceptsValidHmac() throws Exception {
        String token = login("/api/auth/login-student", "rohan.student@visc.edu.in", "Student@1234");
        Course fin = courseRepo.findBySlugIgnoreCase("financial-accounting-gst").orElseThrow();

        MvcResult orderRes = mockMvc.perform(post("/api/payments/create-order")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseId\":" + fin.getId() + "}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode orderJson = objectMapper.readTree(orderRes.getResponse().getContentAsString());
        String orderId = orderJson.get("orderId").asText();

        // Forged signature MUST be rejected
        mockMvc.perform(post("/api/payments/verify")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderId\":\"" + orderId + "\",\"paymentId\":\"pay_fake_123\",\"signature\":\"bad_sig\"}"))
                .andExpect(status().isBadRequest());

        // Valid HMAC signature MUST succeed
        String payId = "pay_mock_verified_test";
        String validSig = paymentService.computeMockSignatureForTest(orderId, payId);
        mockMvc.perform(post("/api/payments/verify")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderId\":\"" + orderId + "\",\"paymentId\":\"" + payId + "\",\"signature\":\"" + validSig + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verified").value(true))
                .andExpect(jsonPath("$.payment.status").value("PAID"));
    }

    @Test
    void assessmentNeverExposesCorrectAnswersToStudent() throws Exception {
        String token = login("/api/auth/login-student", "priya.student@visc.edu.in", "Student@1234");
        Course web = courseRepo.findBySlugIgnoreCase("full-stack-java-react").orElseThrow();

        MvcResult res = mockMvc.perform(get("/api/assessments/" + web.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        String body = res.getResponse().getContentAsString();
        assertFalse(body.contains("correctOptionIndex"), "Correct answers must never be leaked to students!");
        assertFalse(body.contains("explanation"), "Explanations must not be leaked before submission!");
    }

    @Test
    void certificatePdfDownloadsSuccessfullyForCompletedStudent() throws Exception {
        String token = login("/api/auth/login-student", "aarav.student@visc.edu.in", "Student@1234");
        Course web = courseRepo.findBySlugIgnoreCase("full-stack-java-react").orElseThrow();

        MvcResult res = mockMvc.perform(get("/api/certificates/" + web.getId() + "/download")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn();
        assertTrue(res.getResponse().getContentAsByteArray().length > 1000, "Certificate PDF should be non-empty");
    }

    private String login(String endpoint, String identifier, String password) throws Exception {
        MvcResult res = mockMvc.perform(post(endpoint)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"" + identifier + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }
}
