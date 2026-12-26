package in.eduintern.service;

import in.eduintern.exception.ApiException;
import in.eduintern.model.*;
import in.eduintern.repository.*;
import in.eduintern.security.JwtService;
import in.eduintern.security.UserPrincipal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepo;
    private final UniversityRepository universityRepo;
    private final CollegeRepository collegeRepo;
    private final CourseRepository courseRepo;
    private final EnrollmentRepository enrollmentRepo;
    private final OtpTokenRepository otpRepo;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final ActivityLogService activityLog;
    private final boolean devMode;

    public AuthService(
            UserRepository userRepo,
            UniversityRepository universityRepo,
            CollegeRepository collegeRepo,
            CourseRepository courseRepo,
            EnrollmentRepository enrollmentRepo,
            OtpTokenRepository otpRepo,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            ActivityLogService activityLog,
            @Value("${app.dev-mode:true}") boolean devMode) {
        this.userRepo = userRepo;
        this.universityRepo = universityRepo;
        this.collegeRepo = collegeRepo;
        this.courseRepo = courseRepo;
        this.enrollmentRepo = enrollmentRepo;
        this.otpRepo = otpRepo;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.activityLog = activityLog;
        this.devMode = devMode;
    }

    public record AuthResult(String token, User user) {}

    @Transactional
    public AuthResult registerStudent(Map<String, Object> req) {
        String name = str(req, "name");
        String email = str(req, "email").toLowerCase();
        String mobile = normalizeMobile(str(req, "mobile"));
        String password = str(req, "password");

        if (name.isBlank() || email.isBlank() || mobile.isBlank() || password.length() < 8) {
            throw ApiException.badRequest("Name, valid email, 10-digit mobile, and password (min 8 chars) are required.");
        }
        if (userRepo.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("An account with this email already exists.");
        }
        if (userRepo.existsByMobile(mobile)) {
            throw ApiException.conflict("An account with this mobile number already exists.");
        }

        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setMobile(mobile);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole(Role.STUDENT);
        user.setPaymentStatus(PaymentStatus.PENDING);

        Long universityId = longVal(req, "universityId");
        if (universityId != null) {
            University uni = universityRepo.findById(universityId).orElse(null);
            if (uni != null) {
                user.setUniversity(uni);
                user.setUniversityName(uni.getName());
            }
        }
        if (user.getUniversityName() == null || user.getUniversityName().isBlank()) {
            user.setUniversityName(str(req, "universityName"));
        }

        Long collegeId = longVal(req, "collegeId");
        if (collegeId != null) {
            College college = collegeRepo.findById(collegeId).orElse(null);
            if (college != null) {
                user.setCollege(college);
                user.setCollegeName(college.getName());
                if (user.getUniversity() == null && college.getUniversity() != null) {
                    user.setUniversity(college.getUniversity());
                    user.setUniversityName(college.getUniversity().getName());
                }
            }
        }
        if (user.getCollegeName() == null || user.getCollegeName().isBlank()) {
            user.setCollegeName(str(req, "collegeName"));
        }

        user.setUniversityRollNumber(str(req, "universityRollNumber"));
        user.setUniversityRegistrationNumber(str(req, "universityRegistrationNumber"));
        user.setDepartment(str(req, "department"));
        user.setSemester(str(req, "semester"));
        user.setAcademicSession(str(req, "academicSession").isBlank() ? "2026-27" : str(req, "academicSession"));

        Long courseId = longVal(req, "courseId");
        Course selectedCourse = null;
        if (courseId != null) {
            selectedCourse = courseRepo.findById(courseId)
                    .orElseThrow(() -> ApiException.badRequest("Selected course not found."));
            user.setEnrolledCourse(selectedCourse);
        }

        user = userRepo.save(user);

        if (selectedCourse != null) {
            Enrollment e = new Enrollment();
            e.setStudent(user);
            e.setCourse(selectedCourse);
            e.setStatus("PENDING_PAYMENT");
            e.setConsentAccepted(true);
            enrollmentRepo.save(e);
        }

        activityLog.log(user, "STUDENT_REGISTERED", "User", String.valueOf(user.getId()),
                "Registered student " + user.getEmail() + (selectedCourse != null ? " for " + selectedCourse.getTitle() : ""));

        String token = jwtService.generateToken(new UserPrincipal(user));
        return new AuthResult(token, user);
    }

    public AuthResult loginWithPassword(String identifier, String password, Role requiredRole) {
        if (identifier == null || identifier.isBlank() || password == null || password.isBlank()) {
            throw ApiException.badRequest("Email/mobile and password are required.");
        }
        String trimmed = identifier.trim();
        Optional<User> opt = userRepo.findByEmailIgnoreCase(trimmed);
        if (opt.isEmpty()) {
            opt = userRepo.findByMobile(normalizeMobile(trimmed));
        }

        User user = opt.orElseThrow(() -> ApiException.unauthorized("Invalid credentials."));
        if (!user.isActive()) {
            throw ApiException.forbidden("This account has been deactivated. Contact administration.");
        }
        if (requiredRole != null && user.getRole() != requiredRole) {
            throw ApiException.forbidden("Please use the correct login portal for your role (" + user.getRole().name() + ").");
        }
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw ApiException.unauthorized("Invalid credentials.");
        }

        String token = jwtService.generateToken(new UserPrincipal(user));
        return new AuthResult(token, user);
    }

    @Transactional
    public Map<String, Object> requestOtp(String identifier, String purpose) {
        String normalized = identifier == null ? "" : identifier.trim();
        if (normalized.isBlank()) {
            throw ApiException.badRequest("Email or mobile number is required.");
        }
        String cleanPurpose = "RESET_PASSWORD".equalsIgnoreCase(purpose) ? "RESET_PASSWORD" : "LOGIN";

        Optional<User> userOpt = userRepo.findByEmailIgnoreCase(normalized);
        if (userOpt.isEmpty()) {
            userOpt = userRepo.findByMobile(normalizeMobile(normalized));
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("message", "If an account matches the provided identifier, a 6-digit OTP has been issued.");
        res.put("expiresInMinutes", 10);

        if (userOpt.isPresent()) {
            User u = userOpt.get();
            String code = String.format("%06d", RANDOM.nextInt(1_000_000));
            OtpToken otp = new OtpToken();
            otp.setIdentifier(u.getEmail().toLowerCase());
            otp.setCodeHash(passwordEncoder.encode(code));
            otp.setPurpose(cleanPurpose);
            otp.setExpiresAt(Instant.now().plus(10, ChronoUnit.MINUTES));
            otpRepo.save(otp);

            if (devMode) {
                log.info("[DEV OTP] {} purpose={} code={}", u.getEmail(), cleanPurpose, code);
                res.put("devOtpHint", code);
            }
        }
        return res;
    }

    @Transactional
    public AuthResult verifyOtpLogin(String identifier, String code) {
        User user = resolveUserByIdentifier(identifier);
        verifyAndConsumeOtp(user.getEmail(), code, "LOGIN");
        if (!user.isActive()) {
            throw ApiException.forbidden("This account is deactivated.");
        }
        String token = jwtService.generateToken(new UserPrincipal(user));
        return new AuthResult(token, user);
    }

    @Transactional
    public void resetPasswordWithOtp(String identifier, String code, String newPassword) {
        if (newPassword == null || newPassword.length() < 8) {
            throw ApiException.badRequest("New password must be at least 8 characters long.");
        }
        User user = resolveUserByIdentifier(identifier);
        verifyAndConsumeOtp(user.getEmail(), code, "RESET_PASSWORD");
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepo.save(user);
        activityLog.log(user, "PASSWORD_RESET", "User", String.valueOf(user.getId()), "Password reset via verified OTP");
    }

    private User resolveUserByIdentifier(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            throw ApiException.badRequest("Email or mobile number is required.");
        }
        String trimmed = identifier.trim();
        return userRepo.findByEmailIgnoreCase(trimmed)
                .or(() -> userRepo.findByMobile(normalizeMobile(trimmed)))
                .orElseThrow(() -> ApiException.unauthorized("Invalid OTP or identifier."));
    }

    private void verifyAndConsumeOtp(String email, String code, String purpose) {
        if (code == null || !code.matches("\\d{6}")) {
            throw ApiException.badRequest("Please enter a valid 6-digit OTP.");
        }
        OtpToken token = otpRepo.findTopByIdentifierIgnoreCaseAndPurposeAndConsumedFalseOrderByCreatedAtDesc(
                email.toLowerCase(), purpose)
                .orElseThrow(() -> ApiException.unauthorized("No active OTP found. Please request a new OTP."));

        if (token.getExpiresAt().isBefore(Instant.now())) {
            throw ApiException.unauthorized("OTP has expired. Please request a new OTP.");
        }
        if (!passwordEncoder.matches(code, token.getCodeHash())) {
            throw ApiException.unauthorized("Invalid OTP code.");
        }
        token.setConsumed(true);
        otpRepo.save(token);
    }

    private String str(Map<String, Object> m, String key) {
        Object v = m.get(key);
        return v == null ? "" : String.valueOf(v).trim();
    }

    private Long longVal(Map<String, Object> m, String key) {
        Object v = m.get(key);
        if (v == null || String.valueOf(v).isBlank()) return null;
        try {
            return Long.parseLong(String.valueOf(v).trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String normalizeMobile(String raw) {
        if (raw == null) return "";
        String digits = raw.replaceAll("[^0-9]", "");
        if (digits.length() == 12 && digits.startsWith("91")) {
            digits = digits.substring(2);
        }
        return digits;
    }
}
