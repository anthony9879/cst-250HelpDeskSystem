package helpdesk;

import com.fasterxml.jackson.databind.ObjectMapper;
import helpdesk.controller.AuthController;
import helpdesk.controller.TicketController;
import helpdesk.repository.TicketRepository;
import helpdesk.repository.UserRepository;
import helpdesk.service.HelpDeskService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class SecurityAndRenderProfileTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private HelpDeskService helpDeskService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private User requesterSam;
    private User requesterRivera;
    private User staffJordan;

    @BeforeEach
    void setUp() {
        requesterSam = helpDeskService.getUser(1);
        requesterRivera = helpDeskService.getUser(2);
        staffJordan = helpDeskService.getUser(3);
    }

    // =========================================================================
    // 1. UNAUTHENTICATED ENDPOINTS RETURN 401 UNAUTHORIZED (NO FALLBACKS)
    // =========================================================================

    @Test
    @DisplayName("Unauthenticated process-next returns 401 Unauthorized (eliminates Jordan fallback)")
    void testProcessNextUnauthenticatedReturns401() throws Exception {
        mockMvc.perform(post("/api/tickets/process-next"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error", containsString("logged in as staff")));
    }

    @Test
    @DisplayName("Unauthenticated updateStatus returns 401 Unauthorized")
    void testUpdateStatusUnauthenticatedReturns401() throws Exception {
        TicketController.StatusUpdateRequest body = new TicketController.StatusUpdateRequest();
        body.setStatus(Status.IN_PROGRESS);

        mockMvc.perform(put("/api/tickets/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error", containsString("logged in as staff")));
    }

    @Test
    @DisplayName("Unauthenticated closeTicket returns 401 Unauthorized")
    void testCloseTicketUnauthenticatedReturns401() throws Exception {
        TicketController.CloseTicketRequest body = new TicketController.CloseTicketRequest();
        body.setResolutionNote("Fixed issue");

        mockMvc.perform(post("/api/tickets/1/close")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error", containsString("logged in as staff")));
    }

    @Test
    @DisplayName("Unauthenticated getAllTickets returns 401 Unauthorized")
    void testGetAllTicketsUnauthenticatedReturns401() throws Exception {
        mockMvc.perform(get("/api/tickets"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error", containsString("logged in to view all tickets")));
    }

    @Test
    @DisplayName("Unauthenticated getClosedTickets returns 401 Unauthorized")
    void testGetClosedTicketsUnauthenticatedReturns401() throws Exception {
        mockMvc.perform(get("/api/tickets/closed"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error", containsString("logged in as staff")));
    }

    @Test
    @DisplayName("Unauthenticated getQueueSize returns 401 Unauthorized")
    void testGetQueueSizeUnauthenticatedReturns401() throws Exception {
        mockMvc.perform(get("/api/tickets/queue/size"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error", containsString("logged in to view queue size")));
    }

    @Test
    @DisplayName("Unauthenticated submitTicket returns 401 Unauthorized even with userId parameter")
    void testSubmitTicketUnauthenticatedReturns401() throws Exception {
        TicketController.TicketSubmissionRequest req = new TicketController.TicketSubmissionRequest();
        req.setTitle("Spoofed Ticket");
        req.setCategory("Network");
        req.setDescription("Attempting to submit without valid session");
        req.setPriority(Priority.HIGH);
        req.setUserId(1); // Spoofed user ID attempt

        mockMvc.perform(post("/api/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error", containsString("logged in to submit a ticket")));
    }

    @Test
    @DisplayName("Authenticated user submitting ticket with spoofed userId parameter cannot impersonate another user")
    void testAuthenticatedSubmitCannotImpersonateAnotherUser() throws Exception {
        User authenticatedUser = helpDeskService.getUser(1);
        MockHttpSession samSession = new MockHttpSession();
        samSession.setAttribute("currentUser", authenticatedUser);

        TicketController.TicketSubmissionRequest req = new TicketController.TicketSubmissionRequest();
        req.setTitle("Impersonation Attempt");
        req.setCategory("Software");
        req.setDescription("Attempting to attribute ticket to user ID 2");
        req.setPriority(Priority.MEDIUM);
        req.setUserId(2); // Spoofed user ID attempt to blame user 2

        mockMvc.perform(post("/api/tickets")
                        .session(samSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.submittedBy.userID", is(authenticatedUser.getUserID()))) // Strictly attributed to session identity
                .andExpect(jsonPath("$.submittedBy.userID", not(is(2)))); // Cannot be spoofed to user 2
    }

    @Test
    @DisplayName("Unauthenticated getMyTickets returns 401 Unauthorized even with userId parameter")
    void testGetMyTicketsUnauthenticatedReturns401() throws Exception {
        mockMvc.perform(get("/api/tickets/my").param("userId", "1"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error", containsString("logged in to view your tickets")));
    }

    // =========================================================================
    // 2. AUTHORIZATION & ROLE ISOLATION (403 FORBIDDEN)
    // =========================================================================

    @Test
    @DisplayName("Requester attempting staff-only process-next returns 403 Forbidden")
    void testRequesterCannotProcessNext() throws Exception {
        MockHttpSession requesterSession = new MockHttpSession();
        requesterSession.setAttribute("currentUser", requesterSam);

        mockMvc.perform(post("/api/tickets/process-next").session(requesterSession))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error", containsString("Only staff can process tickets")));
    }

    @Test
    @DisplayName("Requester attempting staff-only getAllTickets returns 403 Forbidden")
    void testRequesterCannotGetAllTickets() throws Exception {
        MockHttpSession requesterSession = new MockHttpSession();
        requesterSession.setAttribute("currentUser", requesterSam);

        mockMvc.perform(get("/api/tickets").session(requesterSession))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error", containsString("Only staff can view all tickets")));
    }

    @Test
    @DisplayName("Requester attempting staff-only getClosedTickets returns 403 Forbidden")
    void testRequesterCannotGetClosedTickets() throws Exception {
        MockHttpSession requesterSession = new MockHttpSession();
        requesterSession.setAttribute("currentUser", requesterSam);

        mockMvc.perform(get("/api/tickets/closed").session(requesterSession))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error", containsString("Only staff can view closed tickets")));
    }

    @Test
    @DisplayName("Requester cannot view another requester's ticket details (403 Forbidden)")
    void testRequesterTicketOwnershipEnforced() throws Exception {
        // Create ticket owned by Rivera
        Ticket riveraTicket = helpDeskService.submitTicket(requesterRivera, "Privacy Test", "Network", "Secret Rivera issue", Priority.LOW);

        // Sam attempts to view Rivera's ticket
        MockHttpSession samSession = new MockHttpSession();
        samSession.setAttribute("currentUser", requesterSam);

        mockMvc.perform(get("/api/tickets/" + riveraTicket.getTicketID()).session(samSession))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error", containsString("not authorized to view this ticket")));

        // Staff Jordan can view Rivera's ticket
        MockHttpSession staffSession = new MockHttpSession();
        staffSession.setAttribute("currentUser", staffJordan);

        mockMvc.perform(get("/api/tickets/" + riveraTicket.getTicketID()).session(staffSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticketID", is(riveraTicket.getTicketID())));
    }

    // =========================================================================
    // 3. CREDENTIAL PROTECTION & NO PASSWORD HASH EXPOSURE
    // =========================================================================

    @Test
    @DisplayName("Password hashes and passwords are NEVER exposed in /api/auth/users")
    void testPasswordHashNotExposedInUsersList() throws Exception {
        mockMvc.perform(get("/api/auth/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", not(empty())))
                .andExpect(jsonPath("$[*].passwordHash").doesNotExist())
                .andExpect(jsonPath("$[*].password").doesNotExist());
    }

    @Test
    @DisplayName("Password hashes are NEVER exposed in /api/auth/me")
    void testPasswordHashNotExposedInCurrentUser() throws Exception {
        MockHttpSession staffSession = new MockHttpSession();
        staffSession.setAttribute("currentUser", staffJordan);

        mockMvc.perform(get("/api/auth/me").session(staffSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.userID", is(staffJordan.getUserID())))
                .andExpect(jsonPath("$.email", is(staffJordan.getEmail())));
    }

    // =========================================================================
    // 4. DEMO BYPASS CONTROL & CONFIG ENDPOINT
    // =========================================================================

    @Test
    @DisplayName("/api/auth/config returns demoBypassEnabled status")
    void testAuthConfigEndpoint() throws Exception {
        mockMvc.perform(get("/api/auth/config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.demoBypassEnabled").isBoolean());
    }

    @Test
    @DisplayName("AuthController blocks role/userId bypass when demoBypassEnabled is false")
    void testDemoBypassDisabledBlocksQuickLogin() {
        AuthController hardenedController = new AuthController(helpDeskService, false);

        AuthController.LoginRequest roleReq = new AuthController.LoginRequest();
        roleReq.setRole("tech");

        org.springframework.http.ResponseEntity<?> resRole = hardenedController.login(roleReq, null, null, new MockHttpSession());
        assertEquals(org.springframework.http.HttpStatus.FORBIDDEN, resRole.getStatusCode());

        AuthController.LoginRequest idReq = new AuthController.LoginRequest();
        idReq.setUserId(3);

        org.springframework.http.ResponseEntity<?> resId = hardenedController.login(idReq, null, null, new MockHttpSession());
        assertEquals(org.springframework.http.HttpStatus.FORBIDDEN, resId.getStatusCode());
    }

    // =========================================================================
    // 5. RENDER PROFILE FAIL-SAFE VALIDATION & SEEDING
    // =========================================================================

    @Test
    @DisplayName("Render profile throws IllegalStateException if environment passwords are empty")
    void testRenderProfileFailsSafelyWithoutPasswords() {
        MockEnvironment renderEnv = new MockEnvironment();
        renderEnv.setActiveProfiles("render");

        HelpDeskService testService = new HelpDeskService(userRepository, ticketRepository, renderEnv);
        // Default passwords are empty/null -> Must fail safely
        assertThrows(IllegalStateException.class, testService::init);
    }

    @Test
    @DisplayName("Render profile seeds active team members when credentials are provided")
    void testRenderProfileSeedsActiveTeamMembers() {
        MockEnvironment renderEnv = new MockEnvironment();
        renderEnv.setActiveProfiles("render");

        HelpDeskService testService = new HelpDeskService(userRepository, ticketRepository, renderEnv);
        testService.setHostedCredentials("SafeAnthony2026!", "SafeAudelina2026!", "SafeHenry2026!");
        testService.init();

        User anthony = userRepository.findByEmailIgnoreCase("anthony.barcenas@university.edu").orElse(null);
        User audelina = userRepository.findByEmailIgnoreCase("audelina.vargas@university.edu").orElse(null);
        User henry = userRepository.findByEmailIgnoreCase("henry.barrientos@university.edu").orElse(null);

        assertNotNull(anthony);
        assertEquals(Role.STAFF, anthony.getRole());
        assertEquals("Anthony Barcenas", anthony.getName());

        assertNotNull(audelina);
        assertEquals(Role.REQUESTER, audelina.getRole());
        assertEquals("Audelina Vargas", audelina.getName());

        assertNotNull(henry);
        assertEquals(Role.REQUESTER, henry.getRole());
        assertEquals("Henry Barrientos", henry.getName());
    }
}
