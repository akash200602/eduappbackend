package in.eduintern.controller;

import in.eduintern.exception.ApiException;
import in.eduintern.model.Payment;
import in.eduintern.model.Role;
import in.eduintern.model.User;
import in.eduintern.repository.PaymentRepository;
import in.eduintern.security.CurrentUserService;
import in.eduintern.service.DtoMapper;
import in.eduintern.service.PaymentService;
import in.eduintern.service.PdfService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;
    private final PaymentRepository paymentRepo;
    private final CurrentUserService currentUserService;
    private final PdfService pdfService;
    private final DtoMapper mapper;

    public PaymentController(
            PaymentService paymentService,
            PaymentRepository paymentRepo,
            CurrentUserService currentUserService,
            PdfService pdfService,
            DtoMapper mapper) {
        this.paymentService = paymentService;
        this.paymentRepo = paymentRepo;
        this.currentUserService = currentUserService;
        this.pdfService = pdfService;
        this.mapper = mapper;
    }

    @PostMapping("/create-order")
    public Map<String, Object> createOrder(@RequestBody Map<String, Object> body) {
        User student = currentUserService.getCurrentUser();
        Object cid = body.get("courseId");
        if (cid == null) throw ApiException.badRequest("courseId is required.");
        Long courseId = Long.parseLong(String.valueOf(cid));
        return paymentService.createOrder(student, courseId);
    }

    @PostMapping("/verify")
    public Map<String, Object> verify(@RequestBody Map<String, String> body) {
        User student = currentUserService.getCurrentUser();
        Payment payment = paymentService.verifyPayment(
                student,
                body.get("orderId"),
                body.get("paymentId"),
                body.get("signature")
        );
        return Map.of(
                "verified", true,
                "message", "Payment verified successfully. Your internship enrollment is now active.",
                "payment", mapper.toPaymentMap(payment)
        );
    }

    @GetMapping("/history")
    public List<Map<String, Object>> history() {
        User actor = currentUserService.getCurrentUser();
        List<Payment> list;
        if (actor.getRole() == Role.SUPER_ADMIN) {
            list = paymentRepo.findAllByOrderByCreatedAtDesc();
        } else if (actor.getRole() == Role.COLLEGE_COORDINATOR && actor.getCollege() != null) {
            list = paymentRepo.findByStudentCollegeIdOrderByCreatedAtDesc(actor.getCollege().getId());
        } else {
            list = paymentRepo.findByStudentIdOrderByCreatedAtDesc(actor.getId());
        }
        return list.stream().map(mapper::toPaymentMap).toList();
    }

    @GetMapping("/{id}/receipt")
    public ResponseEntity<byte[]> downloadReceipt(@PathVariable Long id) {
        User actor = currentUserService.getCurrentUser();
        Payment payment = paymentRepo.findById(id)
                .orElseThrow(() -> ApiException.notFound("Payment record not found."));
        currentUserService.assertCanAccessStudent(actor, payment.getStudent());

        byte[] pdf = pdfService.generateReceiptPdf(payment);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"receipt-" + payment.getReceiptNumber() + ".pdf\"")
                .body(pdf);
    }
}
