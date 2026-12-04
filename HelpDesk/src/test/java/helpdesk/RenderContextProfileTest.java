package helpdesk;

import helpdesk.controller.AuthController;
import helpdesk.repository.UserRepository;
import helpdesk.service.HelpDeskService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "ANTHONY_PASSWORD=RenderStaffSecret2026!",
        "AUDELINA_PASSWORD=RenderStudentSecret2026!",
        "HENRY_PASSWORD=RenderFacultySecret2026!"
})
@AutoConfigureMockMvc
@ActiveProfiles("render")
class RenderContextProfileTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private HelpDeskService helpDeskService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private Environment environment;

    @Test
    @DisplayName("Render profile is actively loaded")
    void testRenderProfileIsActive() {
        assertTrue(helpDeskService.isRenderProfile());
        assertEquals("false", environment.getProperty("spring.h2.console.enabled"));
        assertEquals("false", environment.getProperty("helpdesk.security.demo-bypass-enabled"));
    }

    @Test
    @DisplayName("Only active team members are seeded in render profile")
    void testActiveTeamMembersSeededInRenderProfile() {
        assertTrue(userRepository.findByEmailIgnoreCase("anthony.barcenas@university.edu").isPresent());
        assertTrue(userRepository.findByEmailIgnoreCase("audelina.vargas@university.edu").isPresent());
        assertTrue(userRepository.findByEmailIgnoreCase("henry.barrientos@university.edu").isPresent());

        // Confirm old public demo accounts are NOT present
        assertFalse(userRepository.findByEmailIgnoreCase("scarter@roosevelt.edu").isPresent(), "scarter must not be seeded in render profile");
        assertFalse(userRepository.findByEmailIgnoreCase("rivera@roosevelt.edu").isPresent(), "rivera must not be seeded in render profile");
        assertFalse(userRepository.findByEmailIgnoreCase("jlee@roosevelt.edu").isPresent(), "jlee must not be seeded in render profile");
        assertFalse(userRepository.findByEmailIgnoreCase("reese.kruschke@university.edu").isPresent(), "reese must not be seeded in render profile");
        assertFalse(userRepository.findByEmailIgnoreCase("luke.levesque@university.edu").isPresent(), "luke must not be seeded in render profile");
    }

    @Test
    @DisplayName("In render profile, /api/auth/config returns demoBypassEnabled=false")
    void testAuthConfigEndpointInRenderProfile() throws Exception {
        mockMvc.perform(get("/api/auth/config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.demoBypassEnabled", is(false)));
    }

    @Test
    @DisplayName("In render profile, 1-click role bypass login is rejected with 403 Forbidden")
    void testRoleBypassRejectedInRenderProfile() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"tech\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error", is("One-click demo authentication is disabled in this environment. Please sign in with your university email and password.")));
    }

    @Test
    @DisplayName("In render profile, valid credential login succeeds with BCrypt authentication")
    void testValidCredentialLoginInRenderProfile() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"anthony.barcenas@university.edu\",\"password\":\"RenderStaffSecret2026!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Anthony Barcenas")))
                .andExpect(jsonPath("$.role", is("STAFF")))
                .andExpect(jsonPath("$.isStaff", is(true)))
                .andExpect(jsonPath("$.csrfToken").isString());
    }

    @Test
    @DisplayName("In render profile, state-changing requests without CSRF token return 403 Forbidden")
    void testCsrfProtectionEnforcedInRenderProfile() throws Exception {
        // Authenticate as staff Anthony
        org.springframework.mock.web.MockHttpSession session = new org.springframework.mock.web.MockHttpSession();
        User anthony = userRepository.findByEmailIgnoreCase("anthony.barcenas@university.edu").orElseThrow();
        session.setAttribute("currentUser", anthony);
        session.setAttribute(helpdesk.security.CsrfSecurityFilter.CSRF_SESSION_ATTR, "render-csrf-secret-123");

        // Attempt process-next without CSRF header -> 403 Forbidden
        mockMvc.perform(post("/api/tickets/process-next").session(session))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error", is("Invalid or missing CSRF token.")));

        // Attempt process-next with invalid CSRF header -> 403 Forbidden
        mockMvc.perform(post("/api/tickets/process-next")
                        .session(session)
                        .header("X-XSRF-TOKEN", "invalid-token-xyz"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error", is("Invalid or missing CSRF token.")));

        // Attempt process-next with valid CSRF header -> Succeeds
        mockMvc.perform(post("/api/tickets/process-next")
                        .session(session)
                        .header("X-XSRF-TOKEN", "render-csrf-secret-123"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("GET /api/auth/csrf generates and returns a CSRF token")
    void testGetCsrfTokenEndpoint() throws Exception {
        mockMvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.csrfToken").isString());
    }
}
