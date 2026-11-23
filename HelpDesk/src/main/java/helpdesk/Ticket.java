package helpdesk;

import jakarta.persistence.*;

/**
 * One help desk ticket.
 *
 * Set when the ticket is created (by HelpDeskSystem.submitTicket):
 *   ticketID, title, category, description, priority, submissionOrder, submittedBy
 *   status always starts as Status.OPEN
 *
 * Set later by staff:
 *   assignedTo      (when staff processes it)
 *   status          (IN_PROGRESS, then CLOSED)
 *   resolutionNote  (required when closing)
 *
 * Persisted in the PostgreSQL 'tickets' table.
 */
@Entity
@Table(name = "tickets")
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ticket_id")
    private int ticketID;

    @Column(name = "title")
    private String title;

    @Column(nullable = false)
    private String category;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Priority priority;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status;

    @Column(name = "submission_order", nullable = false)
    private int submissionOrder;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "submitted_by_id", nullable = false)
    private User submittedBy;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "assigned_to_id")
    private User assignedTo;

    @Column(name = "resolution_note", columnDefinition = "TEXT")
    private String resolutionNote;

    /**
     * Protected no-arg constructor required by JPA.
     */
    protected Ticket() {
    }

    // ---------- Constructors ----------

    /**
     * Original constructor from console application (title defaults to category).
     */
    public Ticket(int ticketID, String category, String description,
                  Priority priority, int submissionOrder, User submittedBy) {
        this(ticketID, category, category, description, priority, submissionOrder, submittedBy);
    }

    /**
     * Full constructor including short summary title.
     */
    public Ticket(int ticketID, String title, String category, String description,
                  Priority priority, int submissionOrder, User submittedBy) {

        this.ticketID = ticketID;
        this.title = (title != null && !title.trim().isEmpty()) ? title.trim() : category;
        this.category = category;
        this.description = description;
        this.priority = priority;
        this.submissionOrder = submissionOrder;
        this.submittedBy = submittedBy;

        this.status = Status.OPEN;
        this.assignedTo = null;
        this.resolutionNote = null;
    }

    // ---------- Getters ----------

    public int getTicketID() {
        return ticketID;
    }

    public String getTitle() {
        if (title != null && !title.trim().isEmpty()) {
            return title;
        }
        return category;
    }

    public String getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public Priority getPriority() {
        return priority;
    }

    public Status getStatus() {
        return status;
    }

    public int getSubmissionOrder() {
        return submissionOrder;
    }

    public User getSubmittedBy() {
        return submittedBy;
    }

    public User getAssignedTo() {
        return assignedTo;
    }

    public String getResolutionNote() {
        return resolutionNote;
    }

    // ---------- Setters ----------

    public void setTicketID(int ticketID) {
        this.ticketID = ticketID;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setPriority(Priority priority) {
        this.priority = priority;
    }

    public void setSubmissionOrder(int submissionOrder) {
        this.submissionOrder = submissionOrder;
    }

    public void setSubmittedBy(User submittedBy) {
        this.submittedBy = submittedBy;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public void setAssignedTo(User assignedTo) {
        this.assignedTo = assignedTo;
    }

    public void setResolutionNote(String resolutionNote) {
        this.resolutionNote = resolutionNote;
    }

    // ---------- toString ----------

    @Override
    public String toString() {

        String result = "#" + ticketID
                + " [" + priority + "] "
                + (title != null ? title + " (" + category + ")" : category)
                + " - " + description
                + " | Status: " + status
                + " | By: " + (submittedBy != null ? submittedBy.getName() : "Unknown");

        if (assignedTo != null) {
            result += " | Assigned to: " + assignedTo.getName();
        }

        if (resolutionNote != null) {
            result += " | Resolution: " + resolutionNote;
        }

        return result;
    }
}
