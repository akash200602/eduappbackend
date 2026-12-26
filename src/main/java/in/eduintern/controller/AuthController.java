package in.eduintern.controller;

import in.eduintern.model.Role;
import in.eduintern.model.User;
import in.eduintern.security.CurrentUserService;
import in.eduintern.service.AuthService;
import in.eduintern.service.DtoMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final CurrentUserService currentUserService;
    private final DtoMapper mapper;
    private final String cookieName;
    private final boolean cookieSecure;
    private final String cookieSameSite;
    private final long expirationMs;

    public AuthController(
            AuthService authService,
            CurrentUserService currentUserService,
            DtoMapper mapper,
            @Value("${app.jwt.cookie-name}") String cookieName,
            @Value("${app.jwt.cookie-secure:false}") boolean cookieSecure,
            @Value("${app.jwt.cookie-same-site:Lax}") String cookieSameSite,
            @Value("${app.jwt.expiration-ms:86400000}") long expirationMs) {
        this.authService = authService;
        this.currentUserService = currentUserService;
        this.mapper = mapper;
        this.cookieName = cookieName;
        this.cookieSecure = cookieSecure;
        this.cookieSameSite = cookieSameSite;
        this.expirationMs = expirationMs;
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@RequestBody Map<String, Object> body, HttpServletResponse response) {
        AuthService.AuthResult result = authService.registerStudent(body);
        setAuthCookie(response, result.token());
        return ResponseEntity.status(HttpStatus.CREATED).body(buildAuthResponse(result));
    }

    @PostMapping("/login-student")
    public ResponseEntity<Map<String, Object>> loginStudent(@RequestBody Map<String, String> body, HttpServletResponse response) {
        String identifier = body.getOrDefault("identifier", body.getOrDefault("email", body.getOrDefault("mobile", "")));
        AuthService.AuthResult result = authService.loginWithPassword(identifier, body.get("password"), Role.STUDENT);
        setAuthCookie(response, result.token());
        return ResponseEntity.ok(buildAuthResponse(result));
    }

    @PostMapping("/login-coordinator")
    public ResponseEntity<Map<String, Object>> loginCoordinator(@RequestBody Map<String, String> body, HttpServletResponse response) {
        String identifier = body.getOrDefault("identifier", body.getOrDefault("email", ""));
        AuthService.AuthResult result = authService.loginWithPassword(identifier, body.get("password"), Role.COLLEGE_COORDINATOR);
        setAuthCookie(response, result.token());
        return ResponseEntity.ok(buildAuthResponse(result));
    }

    @PostMapping("/login-admin")
    public ResponseEntity<Map<String, Object>> loginAdmin(@RequestBody Map<String, String> body, HttpServletResponse response) {
        String identifier = body.getOrDefault("identifier", body.getOrDefault("email", ""));
        AuthService.AuthResult result = authService.loginWithPassword(identifier, body.get("password"), Role.SUPER_ADMIN);
        setAuthCookie(response, result.token());
        return ResponseEntity.ok(buildAuthResponse(result));
    }

    @PostMapping("/request-otp")
    public ResponseEntity<Map<String, Object>> requestOtp(@RequestBody Map<String, String> body) {
        return ResponseEntity.ok(authService.requestOtp(body.get("identifier"), body.getOrDefault("purpose", "LOGIN")));
    }

    @PostMapping("/verify-otp-login")
    public ResponseEntity<Map<String, Object>> verifyOtpLogin(@RequestBody Map<String, String> body, HttpServletResponse response) {
        AuthService.AuthResult result = authService.verifyOtpLogin(body.get("identifier"), body.get("code"));
        setAuthCookie(response, result.token());
        return ResponseEntity.ok(buildAuthResponse(result));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, Object>> resetPassword(@RequestBody Map<String, String> body) {
        authService.resetPasswordWithOtp(body.get("identifier"), body.get("code"), body.get("newPassword"));
        return ResponseEntity.ok(Map.of("message", "Password updated successfully. You may now sign in."));
    }

    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> me() {
        User u = currentUserService.getCurrentUser();
        return ResponseEntity.ok(Map.of("user", mapper.toUserMap(u)));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, Object>> logout(HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(cookieName, "")
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite(cookieSameSite)
                .path("/")
                .maxAge(0)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        return ResponseEntity.ok(Map.of("message", "Signed out successfully."));
    }

    private void setAuthCookie(HttpServletResponse response, String token) {
        ResponseCookie cookie = ResponseCookie.from(cookieName, token)
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite(cookieSameSite)
                .path("/")
                .maxAge(Duration.ofMillis(expirationMs))
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private Map<String, Object> buildAuthResponse(AuthService.AuthResult result) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("token", result.token());
        m.put("user", mapper.toUserMap(result.user()));
        return m;
    }
}
