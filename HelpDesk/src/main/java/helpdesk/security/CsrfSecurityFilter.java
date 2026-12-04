package helpdesk.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;
import java.util.UUID;

/**
 * Filter that provides CSRF protection for state-changing API requests.
 * Uses the standard Double-Submit / Synchronizer Token pattern:
 * 1. An XSRF-TOKEN cookie is set on the response (readable by client-side JavaScript).
 * 2. Authenticated state-changing requests (POST, PUT, DELETE, PATCH) to /api/** must include
 *    a matching token in the X-XSRF-TOKEN or X-CSRF-TOKEN request header.
 * 3. Enabled in the Render profile and configurable via helpdesk.security.csrf-enabled.
 */
@Component
public class CsrfSecurityFilter extends OncePerRequestFilter {

    public static final String CSRF_SESSION_ATTR = "CSRF_TOKEN";
    public static final String CSRF_COOKIE_NAME = "XSRF-TOKEN";
    public static final String CSRF_HEADER_NAME = "X-XSRF-TOKEN";
    public static final String ALT_CSRF_HEADER_NAME = "X-CSRF-TOKEN";

    private static final Set<String> STATE_CHANGING_METHODS = Set.of("POST", "PUT", "DELETE", "PATCH");

    @Value("${helpdesk.security.csrf-enabled:false}")
    private boolean csrfEnabled;

    public void setCsrfEnabled(boolean csrfEnabled) {
        this.csrfEnabled = csrfEnabled;
    }

    public boolean isCsrfEnabled() {
        return csrfEnabled;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        if (!csrfEnabled) {
            filterChain.doFilter(request, response);
            return;
        }

        String path = request.getRequestURI();
        String method = request.getMethod();

        // Check if there is an active HTTP session
        HttpSession session = request.getSession(false);
        String sessionCsrf = null;

        if (session != null) {
            sessionCsrf = (String) session.getAttribute(CSRF_SESSION_ATTR);
            if (sessionCsrf == null) {
                sessionCsrf = UUID.randomUUID().toString();
                session.setAttribute(CSRF_SESSION_ATTR, sessionCsrf);
            }
            // Ensure XSRF-TOKEN cookie is provided for client script
            setCsrfCookie(request, response, sessionCsrf);
        }

        // Validate CSRF token on state-changing API operations for authenticated users
        if (STATE_CHANGING_METHODS.contains(method) && path.startsWith("/api/")) {
            // Pre-login does not require CSRF token since user is not yet authenticated
            if (!"/api/auth/login".equals(path)) {
                // If user is authenticated, CSRF token is mandatory
                if (session != null && session.getAttribute("currentUser") != null) {
                    String requestCsrf = request.getHeader(CSRF_HEADER_NAME);
                    if (requestCsrf == null || requestCsrf.trim().isEmpty()) {
                        requestCsrf = request.getHeader(ALT_CSRF_HEADER_NAME);
                    }

                    if (sessionCsrf == null || requestCsrf == null || !sessionCsrf.equals(requestCsrf.trim())) {
                        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                        response.setContentType("application/json");
                        response.setCharacterEncoding("UTF-8");
                        response.getWriter().write("{\"error\":\"Invalid or missing CSRF token.\"}");
                        return;
                    }
                }
            }
        }

        filterChain.doFilter(request, response);
    }

    public static void setCsrfCookie(HttpServletRequest request, HttpServletResponse response, String token) {
        Cookie cookie = new Cookie(CSRF_COOKIE_NAME, token);
        cookie.setPath("/");
        cookie.setHttpOnly(false); // Accessible to JavaScript for double-submit header
        if (request.isSecure() || "https".equalsIgnoreCase(request.getHeader("X-Forwarded-Proto"))) {
            cookie.setSecure(true);
        }
        response.addCookie(cookie);
    }
}
