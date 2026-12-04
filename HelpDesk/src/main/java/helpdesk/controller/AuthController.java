package helpdesk.controller;

import helpdesk.User;
import helpdesk.security.CsrfSecurityFilter;
import helpdesk.service.HelpDeskService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final HelpDeskService helpDeskService;
    private final boolean demoBypassEnabled;

    @Autowired
    public AuthController(
            HelpDeskService helpDeskService,
            @Value("${helpdesk.security.demo-bypass-enabled:true}") boolean demoBypassEnabled) {
        this.helpDeskService = helpDeskService;
        this.demoBypassEnabled = demoBypassEnabled;
    }

    @GetMapping("/config")
    public ResponseEntity<?> getAuthConfig() {
        return ResponseEntity.ok(Map.of("demoBypassEnabled", demoBypassEnabled));
    }

    public static class LoginRequest {
        private String email;
        private String password;
        private Integer userId;
        private String role; // optional for 1-click demo from Stitch ('student', 'faculty', 'tech')

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }

        public Integer getUserId() {
            return userId;
        }

        public void setUserId(Integer userId) {
            this.userId = userId;
        }

        public String getRole() {
            return role;
        }

        public void setRole(String role) {
            this.role = role;
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(
            @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse,
            HttpSession session) {
        try {
            User user = null;
            boolean isRoleBypass = request.getRole() != null && !request.getRole().trim().isEmpty() && (request.getEmail() == null || request.getEmail().trim().isEmpty());
            boolean isUserIdBypass = request.getUserId() != null && (request.getEmail() == null || request.getEmail().trim().isEmpty());

            if (isRoleBypass || isUserIdBypass) {
                if (!demoBypassEnabled) {
                    return ResponseEntity.status(HttpStatus.FORBIDDEN)
                            .body(Map.of("error", "One-click demo authentication is disabled in this environment. Please sign in with your university email and password."));
                }
            }

            if (isRoleBypass) {
                // 1-Click Fast Demo by Role (Development only)
                String r = request.getRole().trim().toLowerCase();
                if ("tech".equals(r) || "staff".equals(r)) {
                    user = helpDeskService.getUserByEmail("anthony.barcenas@university.edu");
                    if (user == null) user = helpDeskService.getUserByEmail("luke.levesque@university.edu");
                    if (user == null) user = helpDeskService.getUser(3); // Jordan
                } else if ("faculty".equals(r)) {
                    user = helpDeskService.getUserByEmail("henry.barrientos@university.edu");
                    if (user == null) user = helpDeskService.getUserByEmail("e.martinez@cs.university.edu");
                    if (user == null) user = helpDeskService.getUser(2); // Dr. Rivera
                } else {
                    user = helpDeskService.getUserByEmail("audelina.vargas@university.edu");
                    if (user == null) user = helpDeskService.getUserByEmail("reese.kruschke@university.edu");
                    if (user == null) user = helpDeskService.getUser(1); // Sam Carter
                }
            } else if (isUserIdBypass) {
                // Quick login via user ID (matches original console workflow)
                user = helpDeskService.getUser(request.getUserId());
                if (user == null) {
                    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                            .body(Map.of("error", "No user with ID " + request.getUserId()));
                }
            } else {
                // Email + Password login (secure BCrypt verification)
                user = helpDeskService.authenticate(request.getEmail(), request.getPassword());
            }

            if (user == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "User not found"));
            }

            // Prevent session fixation by rotating session identifier
            if (httpRequest != null) {
                httpRequest.changeSessionId();
            }

            session.setAttribute("currentUser", user);

            // Establish CSRF token for this authenticated session
            String csrfToken = UUID.randomUUID().toString();
            session.setAttribute(CsrfSecurityFilter.CSRF_SESSION_ATTR, csrfToken);
            if (httpRequest != null && httpResponse != null) {
                CsrfSecurityFilter.setCsrfCookie(httpRequest, httpResponse, csrfToken);
            }

            Map<String, Object> response = new HashMap<>();
            response.put("userID", user.getUserID());
            response.put("name", user.getName());
            response.put("role", user.getRole());
            response.put("email", user.getEmail());
            response.put("isStaff", user.isStaff());
            response.put("csrfToken", csrfToken);

            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser(HttpSession session) {
        User user = (User) session.getAttribute("currentUser");
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Not authenticated"));
        }
        Map<String, Object> response = new HashMap<>();
        response.put("userID", user.getUserID());
        response.put("name", user.getName());
        response.put("role", user.getRole());
        response.put("email", user.getEmail());
        response.put("isStaff", user.isStaff());

        String csrfToken = (String) session.getAttribute(CsrfSecurityFilter.CSRF_SESSION_ATTR);
        if (csrfToken != null) {
            response.put("csrfToken", csrfToken);
        }

        return ResponseEntity.ok(response);
    }

    @GetMapping("/csrf")
    public ResponseEntity<?> getCsrfToken(HttpServletRequest request, HttpServletResponse response, HttpSession session) {
        String csrfToken = (String) session.getAttribute(CsrfSecurityFilter.CSRF_SESSION_ATTR);
        if (csrfToken == null) {
            csrfToken = UUID.randomUUID().toString();
            session.setAttribute(CsrfSecurityFilter.CSRF_SESSION_ATTR, csrfToken);
        }
        CsrfSecurityFilter.setCsrfCookie(request, response, csrfToken);
        return ResponseEntity.ok(Map.of("csrfToken", csrfToken));
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpSession session) {
        session.invalidate();
        return ResponseEntity.ok(Map.of("message", "Logged out successfully"));
    }

    @GetMapping("/users")
    public ResponseEntity<List<User>> getAllUsers() {
        return ResponseEntity.ok(helpDeskService.getAllUsers());
    }
}
