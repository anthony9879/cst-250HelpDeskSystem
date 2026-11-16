package helpdesk.service;

import helpdesk.*;
import helpdesk.repository.TicketRepository;
import helpdesk.repository.UserRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Service that connects the REST Controllers to:
 * 1. The in-memory HelpDeskSystem (preserving PriorityQueue, Selection Sort, HashMap, and validation rules).
 * 2. PostgreSQL persistent storage via Spring Data JPA repositories.
 */
@Service
public class HelpDeskService {

    private final HelpDeskSystem helpDeskSystem;
    private final UserRepository userRepository;
    private final TicketRepository ticketRepository;
    private final PasswordEncoder passwordEncoder;

    @Autowired
    public HelpDeskService(UserRepository userRepository, TicketRepository ticketRepository) {
        this.helpDeskSystem = new HelpDeskSystem();
        this.userRepository = userRepository;
        this.ticketRepository = ticketRepository;
        this.passwordEncoder = new BCryptPasswordEncoder();
    }

    /**
     * Initializes database on startup: seeds sample users and loads existing tickets into the in-memory engine.
     */
    @PostConstruct
    @Transactional
    public void init() {
        // Seed users if empty
        if (userRepository.count() == 0) {
            seedSampleUsers();
        }

        // Load all users into the in-memory HelpDeskSystem
        List<User> allUsers = userRepository.findAll();
        for (User u : allUsers) {
            helpDeskSystem.addUser(u);
        }

        // Seed initial tickets if empty (for instant testing)
        if (ticketRepository.count() == 0 && !allUsers.isEmpty()) {
            seedSampleTickets();
        }

        // Load all tickets into HelpDeskSystem (populates PriorityQueue, HashMap, allTickets list)
        List<Ticket> allTickets = ticketRepository.findAll();
        for (Ticket t : allTickets) {
            helpDeskSystem.loadExistingTicket(t);
        }

        int maxOrder = ticketRepository.findMaxSubmissionOrder();
        helpDeskSystem.setNextSubmissionOrder(maxOrder + 1);
    }

    private void seedSampleUsers() {
        // Passwords hashed with BCrypt (never stored in plaintext)
        User sam = new User(1, "Sam Carter", Role.REQUESTER, "scarter@roosevelt.edu",
                passwordEncoder.encode("student123"));
        User rivera = new User(2, "Dr. Rivera", Role.REQUESTER, "rivera@roosevelt.edu",
                passwordEncoder.encode("faculty123"));
        User jordan = new User(3, "Jordan Lee", Role.STAFF, "jlee@roosevelt.edu",
                passwordEncoder.encode("staff123"));
        User casey = new User(4, "Casey Morgan", Role.STAFF, "cmorgan@roosevelt.edu",
                passwordEncoder.encode("staff123"));

        userRepository.save(sam);
        userRepository.save(rivera);
        userRepository.save(jordan);
        userRepository.save(casey);
    }

    private void seedSampleTickets() {
        User sam = userRepository.findByEmailIgnoreCase("scarter@roosevelt.edu").orElse(null);
        User rivera = userRepository.findByEmailIgnoreCase("rivera@roosevelt.edu").orElse(null);

        if (sam != null) {
            Ticket t1 = helpDeskSystem.submitTicket(sam, "Network", "Cannot connect to RooseveltSecure Wi-Fi in Aud 401", Priority.HIGH);
            ticketRepository.save(t1);

            Ticket t2 = helpDeskSystem.submitTicket(sam, "Account", "Need password reset for my Blackboard student account", Priority.MEDIUM);
            ticketRepository.save(t2);
        }

        if (rivera != null) {
            Ticket t3 = helpDeskSystem.submitTicket(rivera, "Hardware", "Projector bulb in Gage Hall 210 is flickering", Priority.LOW);
            ticketRepository.save(t3);

            Ticket t4 = helpDeskSystem.submitTicket(rivera, "Software", "Need MATLAB license renewal for CST 250 lab computers", Priority.HIGH);
            ticketRepository.save(t4);
        }
    }

    // ================= AUTHENTICATION =================

    public User authenticate(String email, String rawPassword) {
        if (email == null || email.trim().isEmpty() || rawPassword == null) {
            throw new IllegalArgumentException("Email and password are required.");
        }
        User user = userRepository.findByEmailIgnoreCase(email.trim())
                .orElseThrow(() -> new IllegalArgumentException("No user found with email " + email));

        if (user.getPasswordHash() == null || !passwordEncoder.matches(rawPassword, user.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid password.");
        }
        return user;
    }

    public User getUser(int userID) {
        User user = helpDeskSystem.getUser(userID);
        if (user == null) {
            user = userRepository.findById(userID).orElse(null);
            if (user != null) {
                helpDeskSystem.addUser(user);
            }
        }
        return user;
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    // ================= TICKET ACTIONS =================

    @Transactional
    public synchronized Ticket submitTicket(User requester, String category, String description, Priority priority) {
        // Enforces existing validation rules, assigns submissionOrder, and enqueues into PriorityQueue
        Ticket ticket = helpDeskSystem.submitTicket(requester, category, description, priority);
        // Persist to PostgreSQL database
        Ticket saved = ticketRepository.save(ticket);
        helpDeskSystem.loadExistingTicket(saved);
        return saved;
    }

    @Transactional
    public synchronized Ticket processNextTicket(User staff) {
        // Validates staff and pulls the highest priority ticket from the PriorityQueue (FIFO for ties)
        Ticket ticket = helpDeskSystem.processNextTicket(staff);
        if (ticket != null) {
            ticket = ticketRepository.save(ticket);
        }
        return ticket;
    }

    @Transactional
    public synchronized Ticket updateStatus(User staff, int ticketID, Status newStatus) {
        // Validates state transitions (cannot close without note, cannot update closed)
        helpDeskSystem.updateStatus(staff, ticketID, newStatus);
        Ticket ticket = helpDeskSystem.searchByID(ticketID);
        return ticketRepository.save(ticket);
    }

    @Transactional
    public synchronized Ticket closeTicket(User staff, int ticketID, String resolutionNote) {
        // Validates mandatory resolution note and that ticket was IN_PROGRESS
        helpDeskSystem.closeTicket(staff, ticketID, resolutionNote);
        Ticket ticket = helpDeskSystem.searchByID(ticketID);
        return ticketRepository.save(ticket);
    }

    // ================= READ ACTIONS =================

    public ArrayList<Ticket> getTicketsByUser(User requester) {
        return helpDeskSystem.getTicketsByUser(requester);
    }

    public Ticket searchByID(int ticketID) {
        return helpDeskSystem.searchByID(ticketID);
    }

    public ArrayList<Ticket> searchByCategory(String category) {
        return helpDeskSystem.searchByCategory(category);
    }

    public ArrayList<Ticket> sortByPriority() {
        return helpDeskSystem.sortByPriority();
    }

    public ArrayList<Ticket> getAllTickets() {
        return helpDeskSystem.getAllTickets();
    }

    public ArrayList<Ticket> getClosedTickets() {
        return helpDeskSystem.getClosedTickets();
    }

    public int getOpenQueueSize() {
        return helpDeskSystem.getOpenQueueSize();
    }
}
