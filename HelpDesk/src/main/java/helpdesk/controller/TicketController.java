package helpdesk.controller;

import helpdesk.Priority;
import helpdesk.Status;
import helpdesk.Ticket;
import helpdesk.User;
import helpdesk.service.HelpDeskService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final HelpDeskService helpDeskService;

    @Autowired
    public TicketController(HelpDeskService helpDeskService) {
        this.helpDeskService = helpDeskService;
    }

    private User getSessionUser(HttpSession session) {
        return (User) session.getAttribute("currentUser");
    }

    // ================= REQUESTER ENDPOINTS =================

    public static class TicketSubmissionRequest {
        private String title;
        private String category;
        private String description;
        private Priority priority;
        private Integer userId; // Optional fallback if session not used

        public String getTitle() {
            return title;
        }

        public void setTitle(String title) {
            this.title = title;
        }

        public String getCategory() {
            return category;
        }

        public void setCategory(String category) {
            this.category = category;
        }

        public String getDescription() {
            return description;
        }

        public void setDescription(String description) {
            this.description = description;
        }

        public Priority getPriority() {
            return priority;
        }

        public void setPriority(Priority priority) {
            this.priority = priority;
        }

        public Integer getUserId() {
            return userId;
        }

        public void setUserId(Integer userId) {
            this.userId = userId;
        }
    }

    @PostMapping
    public ResponseEntity<?> submitTicket(@RequestBody TicketSubmissionRequest request, HttpSession session) {
        try {
            User user = getSessionUser(session);
            if (user == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "You must be logged in to submit a ticket."));
            }

            Ticket ticket = helpDeskService.submitTicket(user, request.getTitle(), request.getCategory(), request.getDescription(), request.getPriority());
            return ResponseEntity.status(HttpStatus.CREATED).body(ticket);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/my")
    public ResponseEntity<?> getMyTickets(HttpSession session) {
        User user = getSessionUser(session);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "You must be logged in to view your tickets."));
        }

        List<Ticket> tickets = helpDeskService.getTicketsByUser(user);
        return ResponseEntity.ok(tickets);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getTicketById(@PathVariable("id") int id, HttpSession session) {
        User user = getSessionUser(session);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "You must be logged in to view ticket details."));
        }

        Ticket ticket = helpDeskService.searchByID(id);
        if (ticket == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "No ticket found with ID " + id));
        }

        // Requesters can only view their own tickets; staff can view any
        if (!user.isStaff() && ticket.getSubmittedBy() != null
                && ticket.getSubmittedBy().getUserID() != user.getUserID()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "You are not authorized to view this ticket."));
        }

        return ResponseEntity.ok(ticket);
    }

    // ================= STAFF ENDPOINTS =================

    @GetMapping
    public ResponseEntity<?> getAllTickets(
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "sorted", required = false) String sorted,
            HttpSession session) {

        User user = getSessionUser(session);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "You must be logged in to view all tickets."));
        }
        if (!user.isStaff()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Only staff can view all tickets."));
        }

        if (category != null && !category.trim().isEmpty()) {
            return ResponseEntity.ok(helpDeskService.searchByCategory(category));
        }

        if ("priority".equalsIgnoreCase(sorted)) {
            // Uses Selection Sort from HelpDeskSystem
            return ResponseEntity.ok(helpDeskService.sortByPriority());
        }

        return ResponseEntity.ok(helpDeskService.getAllTickets());
    }

    @GetMapping("/queue/size")
    public ResponseEntity<?> getQueueSize(HttpSession session) {
        User user = getSessionUser(session);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "You must be logged in to view queue size."));
        }
        return ResponseEntity.ok(Map.of("size", helpDeskService.getOpenQueueSize()));
    }

    @PostMapping("/process-next")
    public ResponseEntity<?> processNextTicket(HttpSession session) {
        try {
            User user = getSessionUser(session);
            if (user == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "You must be logged in as staff to process tickets."));
            }
            if (!user.isStaff()) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Only staff can process tickets."));
            }

            Ticket next = helpDeskService.processNextTicket(user);
            if (next == null) {
                return ResponseEntity.ok(Map.of("message", "Queue is empty. No open tickets to process."));
            }
            return ResponseEntity.ok(next);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    public static class StatusUpdateRequest {
        private Status status;

        public Status getStatus() {
            return status;
        }

        public void setStatus(Status status) {
            this.status = status;
        }
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<?> updateStatus(
            @PathVariable("id") int id,
            @RequestBody StatusUpdateRequest request,
            HttpSession session) {
        try {
            User user = getSessionUser(session);
            if (user == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "You must be logged in as staff to update status."));
            }
            if (!user.isStaff()) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Only staff can update status."));
            }

            Ticket updated = helpDeskService.updateStatus(user, id, request.getStatus());
            return ResponseEntity.ok(updated);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    public static class CloseTicketRequest {
        private String resolutionNote;

        public String getResolutionNote() {
            return resolutionNote;
        }

        public void setResolutionNote(String resolutionNote) {
            this.resolutionNote = resolutionNote;
        }
    }

    @PostMapping("/{id}/close")
    public ResponseEntity<?> closeTicket(
            @PathVariable("id") int id,
            @RequestBody CloseTicketRequest request,
            HttpSession session) {
        try {
            User user = getSessionUser(session);
            if (user == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "You must be logged in as staff to close tickets."));
            }
            if (!user.isStaff()) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Only staff can close tickets."));
            }

            Ticket closed = helpDeskService.closeTicket(user, id, request.getResolutionNote());
            return ResponseEntity.ok(closed);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/closed")
    public ResponseEntity<?> getClosedTickets(HttpSession session) {
        User user = getSessionUser(session);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "You must be logged in as staff to view closed tickets."));
        }
        if (!user.isStaff()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Only staff can view closed tickets."));
        }
        return ResponseEntity.ok(helpDeskService.getClosedTickets());
    }
}
