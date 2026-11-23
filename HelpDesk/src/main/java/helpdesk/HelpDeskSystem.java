package helpdesk;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.PriorityQueue;

/**
 * The "brain" of the app. Holds every ticket and user, and does all the work.
 * REST Controllers and Main call these methods to get things done.
 *
 * Data structures and what each one is for:
 *   allTickets   ArrayList      every ticket ever made, in submission order (used for linear search and sorting)
 *   ticketsByID  HashMap        ticket ID -> ticket, for fast lookup by ID
 *   openQueue    PriorityQueue  only OPEN tickets; poll() always hands back the most urgent one
 *   users        HashMap        user ID -> user, for simulated login
 *
 * Any rule that gets broken (blank description, unknown ID, non-staff doing staff work)
 * throws an IllegalArgumentException with a message.
 */
public class HelpDeskSystem {

    private ArrayList<Ticket> allTickets;
    private HashMap<Integer, Ticket> ticketsByID;
    private PriorityQueue<Ticket> openQueue;
    private HashMap<Integer, User> users;

    private int nextTicketID;        // starts at 1, goes up by 1 for each new ticket
    private int nextSubmissionOrder; // starts at 1, goes up by 1 for each new ticket

    public HelpDeskSystem() {
        allTickets = new ArrayList<>();
        ticketsByID = new HashMap<>();
        users = new HashMap<>();

        nextTicketID = 1;
        nextSubmissionOrder = 1;

        // The comparator tells the PriorityQueue how to order tickets, so Java does the ordering for us.
        //   Rule 1: lower priority rank comes first (HIGH = 1, MEDIUM = 2, LOW = 3)
        //   Rule 2: if the ranks tie, lower submissionOrder comes first (first come, first served)
        Comparator<Ticket> urgencyOrder =
                Comparator.comparingInt((Ticket t) -> t.getPriority().getRank())
                          .thenComparingInt(t -> t.getSubmissionOrder());

        openQueue = new PriorityQueue<>(urgencyOrder);
    }

    // ================= USERS =================

    public void addUser(User user) {
        if (user != null) {
            users.put(user.getUserID(), user);
        }
    }

    public User getUser(int userID) {
        // HashMap.get returns null if no user has that ID
        return users.get(userID);
    }

    public HashMap<Integer, User> getAllUsers() {
        return new HashMap<>(users);
    }

    // ================= REQUESTER ACTIONS =================

    /**
     * Creates a new ticket and adds it to all three ticket structures (default title = category).
     */
    public Ticket submitTicket(User requester, String category, String description, Priority priority) {
        return submitTicket(requester, category, category, description, priority);
    }

    /**
     * Creates a new ticket with a title and adds it to all three ticket structures.
     * Returns the new ticket so caller can process or save it.
     */
    public Ticket submitTicket(User requester, String title, String category, String description, Priority priority) {
        // ----- Validation -----
        if (requester == null) {
            throw new IllegalArgumentException("You must be logged in to submit a ticket.");
        }
        if (category == null || category.trim().isEmpty()) {
            throw new IllegalArgumentException("Category cannot be empty.");
        }
        if (description == null || description.trim().isEmpty()) {
            throw new IllegalArgumentException("Description cannot be empty.");
        }
        if (priority == null) {
            throw new IllegalArgumentException("Invalid priority. Choose High, Medium, or Low.");
        }

        // ----- Build the ticket -----
        Ticket ticket = new Ticket(nextTicketID, title, category.trim(), description.trim(),
                                   priority, nextSubmissionOrder, requester);

        // ----- Store it everywhere it belongs -----
        allTickets.add(ticket);                        // full history list
        ticketsByID.put(ticket.getTicketID(), ticket); // fast lookup by ID
        openQueue.offer(ticket);                       // the queue places it by urgency, no sorting needed

        // ----- Get ready for the next ticket -----
        nextTicketID++;
        nextSubmissionOrder++;

        return ticket;
    }

    /**
     * Synchronizes a ticket loaded from PostgreSQL into the in-memory structures.
     */
    public synchronized void loadExistingTicket(Ticket ticket) {
        if (ticket == null) return;

        // Remove old instance if updating
        ticketsByID.put(ticket.getTicketID(), ticket);

        // Update list
        boolean existsInList = false;
        for (int i = 0; i < allTickets.size(); i++) {
            if (allTickets.get(i).getTicketID() == ticket.getTicketID()) {
                allTickets.set(i, ticket);
                existsInList = true;
                break;
            }
        }
        if (!existsInList) {
            allTickets.add(ticket);
        }

        // Manage PriorityQueue: only OPEN tickets belong in openQueue
        openQueue.removeIf(t -> t.getTicketID() == ticket.getTicketID());
        if (ticket.getStatus() == Status.OPEN) {
            openQueue.offer(ticket);
        }

        // Keep ID sequence aligned
        if (ticket.getTicketID() >= nextTicketID) {
            nextTicketID = ticket.getTicketID() + 1;
        }
        if (ticket.getSubmissionOrder() >= nextSubmissionOrder) {
            nextSubmissionOrder = ticket.getSubmissionOrder() + 1;
        }
    }

    /**
     * Returns only the tickets this requester submitted.
     */
    public ArrayList<Ticket> getTicketsByUser(User requester) {
        ArrayList<Ticket> results = new ArrayList<>();
        if (requester == null) {
            return results;
        }
        for (Ticket t : allTickets) {
            if (t.getSubmittedBy() != null && t.getSubmittedBy().getUserID() == requester.getUserID()) {
                results.add(t);
            }
        }
        return results;
    }

    // ================= SEARCHING =================

    /**
     * Fast lookup using the HashMap.
     * Returns null if no ticket has that ID.
     */
    public Ticket searchByID(int ticketID) {
        return ticketsByID.get(ticketID);
    }

    /**
     * LINEAR SEARCH: check every ticket one by one.
     * Case-insensitive, so "network", "Network", and "NETWORK" all match.
     */
    public ArrayList<Ticket> searchByCategory(String category) {
        ArrayList<Ticket> results = new ArrayList<>();
        if (category == null) {
            return results;
        }
        String target = category.trim();

        for (Ticket t : allTickets) {
            if (t.getCategory().equalsIgnoreCase(target)) {
                results.add(t);
            }
        }
        return results;
    }

    // ================= SORTING =================

    /**
     * SELECTION SORT by priority (HIGH first), tiebreak by submissionOrder.
     * Works on a COPY so the real allTickets order is never changed.
     * This is for DISPLAYING the list. The PriorityQueue is what actually picks the next ticket.
     */
    public ArrayList<Ticket> sortByPriority() {
        ArrayList<Ticket> copy = new ArrayList<>(allTickets);
        int size = copy.size();

        for (int i = 0; i < size - 1; i++) {
            // Assume the ticket at position i is the most urgent one left
            int minIndex = i;

            // Look through the rest of the list for anything more urgent
            for (int j = i + 1; j < size; j++) {
                if (isMoreUrgent(copy.get(j), copy.get(minIndex))) {
                    minIndex = j;
                }
            }

            // Swap the most urgent ticket into position i
            if (minIndex != i) {
                Ticket temp = copy.get(i);
                copy.set(i, copy.get(minIndex));
                copy.set(minIndex, temp);
            }
        }
        return copy;
    }

    /**
     * Helper for the Selection Sort. Same rules as the PriorityQueue comparator:
     * lower rank wins, and if ranks tie, the one submitted first wins.
     */
    private boolean isMoreUrgent(Ticket a, Ticket b) {
        int rankA = a.getPriority().getRank();
        int rankB = b.getPriority().getRank();

        if (rankA != rankB) {
            return rankA < rankB;
        }
        return a.getSubmissionOrder() < b.getSubmissionOrder();
    }

    // ================= STAFF ACTIONS =================

    /**
     * Takes the most urgent OPEN ticket off the queue and assigns it to this staff member.
     * Returns null if the queue is empty.
     */
    public Ticket processNextTicket(User staff) {
        checkStaff(staff);

        Ticket next = openQueue.poll(); // removes and returns the most urgent ticket
        if (next == null) {
            return null; // nothing waiting
        }

        next.setStatus(Status.IN_PROGRESS);
        next.setAssignedTo(staff);
        return next;
    }

    /**
     * Lets staff change a ticket's status to OPEN or IN_PROGRESS.
     * Closing goes through closeTicket() instead, because closing needs a resolution note.
     */
    public void updateStatus(User staff, int ticketID, Status newStatus) {
        checkStaff(staff);
        Ticket ticket = findTicketOrThrow(ticketID);

        if (newStatus == null) {
            throw new IllegalArgumentException("Invalid status.");
        }
        if (newStatus == Status.CLOSED) {
            throw new IllegalArgumentException("Use Close Ticket to close a ticket, a resolution note is required.");
        }
        if (ticket.getStatus() == Status.CLOSED) {
            throw new IllegalArgumentException("Ticket #" + ticketID + " is already closed.");
        }
        if (ticket.getStatus() == newStatus) {
            throw new IllegalArgumentException("Ticket #" + ticketID + " is already " + newStatus + ".");
        }

        if (newStatus == Status.OPEN) {
            // Moving back to OPEN: unassign it and put it back in the queue,
            // otherwise it would never get processed again.
            // It keeps its original submissionOrder, so it keeps its place in line.
            ticket.setStatus(Status.OPEN);
            ticket.setAssignedTo(null);
            openQueue.offer(ticket);
        } else {
            // Moving OPEN -> IN_PROGRESS by hand: take it out of the queue
            // so "process next" doesn't hand it out a second time.
            openQueue.remove(ticket);
            ticket.setStatus(Status.IN_PROGRESS);
            ticket.setAssignedTo(staff);
        }
    }

    /**
     * Closes a ticket. A resolution note is REQUIRED.
     */
    public void closeTicket(User staff, int ticketID, String resolutionNote) {
        checkStaff(staff);
        Ticket ticket = findTicketOrThrow(ticketID);

        if (ticket.getStatus() != Status.IN_PROGRESS) {
            throw new IllegalArgumentException("Only IN_PROGRESS tickets can be closed. Ticket #"
                    + ticketID + " is " + ticket.getStatus() + ".");
        }
        if (resolutionNote == null || resolutionNote.trim().isEmpty()) {
            throw new IllegalArgumentException("A resolution note is required to close a ticket.");
        }

        ticket.setResolutionNote(resolutionNote.trim());
        ticket.setStatus(Status.CLOSED);
    }

    /**
     * Returns every ticket with status CLOSED (history view).
     */
    public ArrayList<Ticket> getClosedTickets() {
        ArrayList<Ticket> results = new ArrayList<>();
        for (Ticket t : allTickets) {
            if (t.getStatus() == Status.CLOSED) {
                results.add(t);
            }
        }
        return results;
    }

    /**
     * Returns every ticket (staff "view all").
     * Gives back a copy so nothing outside this class can change the real list.
     */
    public ArrayList<Ticket> getAllTickets() {
        return new ArrayList<>(allTickets);
    }

    /**
     * How many tickets are waiting to be processed.
     */
    public int getOpenQueueSize() {
        return openQueue.size();
    }

    public int getNextSubmissionOrder() {
        return nextSubmissionOrder;
    }

    public void setNextSubmissionOrder(int order) {
        this.nextSubmissionOrder = order;
    }

    public void clear() {
        allTickets.clear();
        ticketsByID.clear();
        openQueue.clear();
        users.clear();
        nextTicketID = 1;
        nextSubmissionOrder = 1;
    }

    // ================= PRIVATE HELPERS =================

    /**
     * Throws if this user is missing or is not staff.
     */
    private void checkStaff(User user) {
        if (user == null || !user.isStaff()) {
            throw new IllegalArgumentException("Only staff can do that.");
        }
    }

    /**
     * Looks up a ticket and throws if it doesn't exist.
     */
    private Ticket findTicketOrThrow(int ticketID) {
        Ticket ticket = searchByID(ticketID);
        if (ticket == null) {
            throw new IllegalArgumentException("No ticket with ID " + ticketID + ".");
        }
        return ticket;
    }
}
