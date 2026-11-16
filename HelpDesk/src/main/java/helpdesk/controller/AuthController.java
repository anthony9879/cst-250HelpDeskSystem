package helpdesk.controller;

import helpdesk.User;
import helpdesk.service.HelpDeskService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final HelpDeskService helpDeskService;

    @Autowired
    public AuthController(HelpDeskService helpDeskService) {
        this.helpDeskService = helpDeskService;
    }

    public static class LoginRequest {
        private String email;
        private String password;
        private Integer userId;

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
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request, HttpSession session) {
        try {
            User user;
            if (request.getUserId() != null && (request.getEmail() == null || request.getEmail().isEmpty())) {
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

            session.setAttribute("currentUser", user);

            Map<String, Object> response = new HashMap<>();
            response.put("userID", user.getUserID());
            response.put("name", user.getName());
            response.put("role", user.getRole());
            response.put("email", user.getEmail());
            response.put("isStaff", user.isStaff());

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
        return ResponseEntity.ok(response);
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
