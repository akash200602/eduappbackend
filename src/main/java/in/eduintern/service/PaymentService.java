package in.eduintern.service;

import in.eduintern.exception.ApiException;
import in.eduintern.model.*;
import in.eduintern.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepo;
    private final CourseRepository courseRepo;
    private final UserRepository userRepo;
    private final EnrollmentRepository enrollmentRepo;
    private final ActivityLogService activityLog;

    private final String provider;
    private final String razorpayKeyId;
    private final String razorpayKeySecret;
    private final String mockSecret;

    public PaymentService(
            PaymentRepository paymentRepo,
            CourseRepository courseRepo,
            UserRepository userRepo,
            EnrollmentRepository enrollmentRepo,
            ActivityLogService activityLog,
            @Value("${app.payment.provider:MOCK}") String provider,
            @Value("${app.payment.razorpay.key-id:}") String razorpayKeyId,
            @Value("${app.payment.razorpay.key-secret:}") String razorpayKeySecret,
            @Value("${app.payment.mock-secret}") String mockSecret) {
        this.paymentRepo = paymentRepo;
        this.courseRepo = courseRepo;
        this.userRepo = userRepo;
        this.enrollmentRepo = enrollmentRepo;
        this.activityLog = activityLog;
        this.provider = provider.toUpperCase();
        this.razorpayKeyId = razorpayKeyId;
        this.razorpayKeySecret = razorpayKeySecret;
        this.mockSecret = mockSecret;
    }

    @Transactional
    public Map<String, Object> createOrder(User student, Long courseId) {
        Course course = courseRepo.findById(courseId)
                .orElseThrow(() -> ApiException.notFound("Course not found."));
        if (!course.isActive()) {
            throw ApiException.badRequest("This course is currently not accepting enrollments.");
        }

        // Check if already paid for this course
        Optional<Payment> existingPaid = paymentRepo.findTopByStudentIdAndCourseIdAndStatusOrderByPaidAtDesc(
                student.getId(), courseId, PaymentStatus.PAID);
        if (existingPaid.isPresent()) {
            throw ApiException.conflict("Payment has already been completed for this course.");
        }

        String orderId = ("MOCK".equals(provider) ? "order_mock_" : "order_rzp_")
                + UUID.randomUUID().toString().replace("-", "").substring(0, 14);
        String receiptNumber = "EDU-RCP-" + LocalDate.now().getYear() + "-"
                + String.format("%06d", Math.abs(orderId.hashCode()) % 1_000_000);

        Payment payment = new Payment();
        payment.setStudent(student);
        payment.setCourse(course);
        payment.setOrderId(orderId);
        payment.setReceiptNumber(receiptNumber);
        payment.setAmount(course.getFeeInr());
        payment.setCurrency("INR");
        payment.setStatus(PaymentStatus.CREATED);
        payment.setProvider(provider);
        paymentRepo.save(payment);

        // Ensure pending enrollment record exists
        enrollmentRepo.findByStudentIdAndCourseId(student.getId(), course.getId())
                .orElseGet(() -> {
                    Enrollment e = new Enrollment();
                    e.setStudent(student);
                    e.setCourse(course);
                    e.setStatus("PENDING_PAYMENT");
                    e.setConsentAccepted(true);
                    return enrollmentRepo.save(e);
                });

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("orderId", orderId);
        response.put("paymentDbId", payment.getId());
        response.put("receiptNumber", receiptNumber);
        response.put("amount", course.getFeeInr());
        response.put("amountPaise", course.getFeeInr().multiply(java.math.BigDecimal.valueOf(100)).longValue());
        response.put("currency", "INR");
        response.put("provider", provider);
        response.put("courseId", course.getId());
        response.put("courseTitle", course.getTitle());

        if ("RAZORPAY".equals(provider)) {
            if (razorpayKeyId.isBlank() || razorpayKeySecret.isBlank()) {
                throw ApiException.badRequest("Razorpay credentials are not configured on the server.");
            }
            response.put("keyId", razorpayKeyId);
        } else {
            // In MOCK mode provide a server-signed challenge token so client cannot blindly mark arbitrary IDs as PAID
            String mockPaymentId = "pay_mock_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
            String signature = hmacSha256Hex(orderId + "|" + mockPaymentId, mockSecret);
            response.put("mockCheckout", true);
            response.put("suggestedMockPaymentId", mockPaymentId);
            response.put("suggestedMockSignature", signature);
            response.put("note", "Development mock payment provider active. Server still verifies HMAC-SHA256 signature.");
        }
        return response;
    }

    @Transactional
    public Payment verifyPayment(User student, String orderId, String paymentId, String signature) {
        if (orderId == null || orderId.isBlank() || paymentId == null || paymentId.isBlank() || signature == null || signature.isBlank()) {
            throw ApiException.badRequest("orderId, paymentId, and signature are all required for payment verification.");
        }

        Payment payment = paymentRepo.findByOrderId(orderId)
                .orElseThrow(() -> ApiException.notFound("Payment order not found."));

        if (!payment.getStudent().getId().equals(student.getId()) && student.getRole() != Role.SUPER_ADMIN) {
            throw ApiException.forbidden("You cannot verify another student's payment.");
        }

        if (payment.getStatus() == PaymentStatus.PAID) {
            return payment;
        }

        String secretToUse = "RAZORPAY".equals(payment.getProvider()) ? razorpayKeySecret : mockSecret;
        if (secretToUse == null || secretToUse.isBlank()) {
            throw ApiException.badRequest("Payment verification secret is not configured.");
        }

        String expected = hmacSha256Hex(orderId + "|" + paymentId, secretToUse);
        boolean valid = MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                signature.trim().toLowerCase().getBytes(StandardCharsets.UTF_8)
        );

        if (!valid) {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setGatewayResponse("{\"verified\":false,\"reason\":\"Signature mismatch\"}");
            paymentRepo.save(payment);
            throw ApiException.badRequest("Payment signature verification failed. Transaction was not marked as paid.");
        }

        payment.setPaymentId(paymentId);
        payment.setStatus(PaymentStatus.PAID);
        payment.setPaidAt(Instant.now());
        payment.setGatewayResponse("{\"verified\":true,\"provider\":\"" + payment.getProvider() + "\"}");
        paymentRepo.save(payment);

        // Update student enrollment & payment status atomically
        User payer = payment.getStudent();
        payer.setEnrolledCourse(payment.getCourse());
        payer.setPaymentStatus(PaymentStatus.PAID);
        payer.setPaymentRef(paymentId);
        userRepo.save(payer);

        Enrollment enrollment = enrollmentRepo.findByStudentIdAndCourseId(payer.getId(), payment.getCourse().getId())
                .orElseGet(() -> {
                    Enrollment e = new Enrollment();
                    e.setStudent(payer);
                    e.setCourse(payment.getCourse());
                    return e;
                });
        enrollment.setStatus("ACTIVE");
        enrollment.setConsentAccepted(true);
        enrollmentRepo.save(enrollment);

        activityLog.log(payer, "PAYMENT_VERIFIED", "Payment", payment.getOrderId(),
                "Verified " + payment.getProvider() + " payment INR " + payment.getAmount() + " for " + payment.getCourse().getTitle());

        return payment;
    }

    public String computeMockSignatureForTest(String orderId, String paymentId) {
        return hmacSha256Hex(orderId + "|" + paymentId, mockSecret);
    }

    private String hmacSha256Hex(String data, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] raw = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(raw.length * 2);
            for (byte b : raw) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to compute HMAC-SHA256 signature", ex);
        }
    }
}
