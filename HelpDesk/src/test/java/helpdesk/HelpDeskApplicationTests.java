package helpdesk;

import helpdesk.service.HelpDeskService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("dev")
class HelpDeskApplicationTests {

    @Autowired
    private HelpDeskService helpDeskService;

    private User requester;
    private User staff;

    @BeforeEach
    void setUp() {
        requester = helpDeskService.getUser(1); // Sam Carter
        staff = helpDeskService.getUser(3);     // Jordan Lee
    }

    @Test
    @DisplayName("Context loads successfully")
    void contextLoads() {
        assertNotNull(helpDeskService);
    }

    @Test
    @DisplayName("Ticket submission enqueues with correct properties")
    void testTicketSubmission() {
        Ticket t = helpDeskService.submitTicket(requester, "Software", "IntelliJ IDEA won't launch", Priority.HIGH);
        assertNotNull(t);
        assertTrue(t.getTicketID() > 0);
        assertEquals(Status.OPEN, t.getStatus());
        assertEquals(Priority.HIGH, t.getPriority());
        assertEquals("Software", t.getCategory());
        assertEquals(requester.getUserID(), t.getSubmittedBy().getUserID());
    }

    @Test
    @DisplayName("PriorityQueue processes HIGH priority before MEDIUM and LOW")
    void testPriorityOrdering() {
        // Drain queue first to test relative order cleanly
        while (helpDeskService.getOpenQueueSize() > 0) {
            helpDeskService.processNextTicket(staff);
        }

        // Submit Low, then Medium, then High
        Ticket low = helpDeskService.submitTicket(requester, "Hardware", "Mouse scroll wheel loose", Priority.LOW);
        Ticket medium = helpDeskService.submitTicket(requester, "Account", "Update display name", Priority.MEDIUM);
        Ticket high = helpDeskService.submitTicket(requester, "Network", "Exam server unreachable", Priority.HIGH);

        // Process next ticket - must be HIGH
        Ticket firstProcessed = helpDeskService.processNextTicket(staff);
        assertNotNull(firstProcessed);
        assertEquals(high.getTicketID(), firstProcessed.getTicketID());
        assertEquals(Priority.HIGH, firstProcessed.getPriority());
        assertEquals(Status.IN_PROGRESS, firstProcessed.getStatus());
        assertEquals(staff.getUserID(), firstProcessed.getAssignedTo().getUserID());
    }

    @Test
    @DisplayName("FIFO processing for tickets with identical priority")
    void testFifoForEqualPriority() {
        // Drain queue first
        while (helpDeskService.getOpenQueueSize() > 0) {
            helpDeskService.processNextTicket(staff);
        }

        Ticket first = helpDeskService.submitTicket(requester, "Network", "First ticket", Priority.HIGH);
        Ticket second = helpDeskService.submitTicket(requester, "Network", "Second ticket", Priority.HIGH);

        assertTrue(first.getSubmissionOrder() < second.getSubmissionOrder());

        Ticket polled = helpDeskService.processNextTicket(staff);
        assertNotNull(polled);
        assertEquals(first.getTicketID(), polled.getTicketID(), "FIFO must process the first submitted ticket first");
    }

    @Test
    @DisplayName("Non-staff cannot process or close tickets")
    void testStaffAuthorizationRules() {
        assertThrows(IllegalArgumentException.class, () -> {
            helpDeskService.processNextTicket(requester);
        });

        Ticket t = helpDeskService.submitTicket(requester, "Software", "Test issue", Priority.MEDIUM);
        assertThrows(IllegalArgumentException.class, () -> {
            helpDeskService.updateStatus(requester, t.getTicketID(), Status.IN_PROGRESS);
        });
    }

    @Test
    @DisplayName("Ticket cannot be closed without a resolution note")
    void testResolutionNoteRequirement() {
        Ticket t = helpDeskService.submitTicket(requester, "Hardware", "Monitor flickering", Priority.HIGH);
        helpDeskService.updateStatus(staff, t.getTicketID(), Status.IN_PROGRESS);

        // Blank resolution note should throw IllegalArgumentException
        assertThrows(IllegalArgumentException.class, () -> {
            helpDeskService.closeTicket(staff, t.getTicketID(), "");
        });

        // Valid note closes ticket
        Ticket closed = helpDeskService.closeTicket(staff, t.getTicketID(), "Replaced HDMI cable");
        assertEquals(Status.CLOSED, closed.getStatus());
        assertEquals("Replaced HDMI cable", closed.getResolutionNote());
    }

    @Test
    @DisplayName("Selection Sort orders tickets by Priority (HIGH -> MEDIUM -> LOW)")
    void testSelectionSortByPriority() {
        ArrayList<Ticket> sorted = helpDeskService.sortByPriority();
        assertFalse(sorted.isEmpty());

        for (int i = 0; i < sorted.size() - 1; i++) {
            int rankA = sorted.get(i).getPriority().getRank();
            int rankB = sorted.get(i + 1).getPriority().getRank();
            assertTrue(rankA <= rankB, "Higher rank (lower priority) must not appear before lower rank");
        }
    }
}
