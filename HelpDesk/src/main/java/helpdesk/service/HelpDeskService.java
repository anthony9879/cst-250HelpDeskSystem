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
        // Seed users if missing
        seedSampleUsers();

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

    private void seedUserIfMissing(int id, String name, Role role, String email, String password) {
        if (userRepository.findByEmailIgnoreCase(email).isEmpty()) {
            userRepository.save(new User(id, name, role, email, passwordEncoder.encode(password)));
        }
    }

    private void seedSampleUsers() {
        // Passwords hashed with BCrypt (never stored in plaintext)
        seedUserIfMissing(1, "Sam Carter", Role.REQUESTER, "scarter@roosevelt.edu", "student123");
        seedUserIfMissing(2, "Dr. Rivera", Role.REQUESTER, "rivera@roosevelt.edu", "faculty123");
        seedUserIfMissing(3, "Jordan Lee", Role.STAFF, "jlee@roosevelt.edu", "staff123");
        seedUserIfMissing(4, "Casey Morgan", Role.STAFF, "cmorgan@roosevelt.edu", "staff123");

        // Stitch UI Demo Accounts
        seedUserIfMissing(5, "Reese Kruschke", Role.REQUESTER, "reese.kruschke@university.edu", "campusSecure2026!");
        seedUserIfMissing(6, "Dr. Elena Martinez", Role.REQUESTER, "e.martinez@cs.university.edu", "campusSecure2026!");
        seedUserIfMissing(7, "Luke Levesque", Role.STAFF, "luke.levesque@university.edu", "campusSecure2026!");
    }

    private void seedSampleTickets() {
        User sam = userRepository.findByEmailIgnoreCase("scarter@roosevelt.edu").orElse(null);
        User rivera = userRepository.findByEmailIgnoreCase("rivera@roosevelt.edu").orElse(null);
        User reese = userRepository.findByEmailIgnoreCase("reese.kruschke@university.edu").orElse(null);
        User elena = userRepository.findByEmailIgnoreCase("e.martinez@cs.university.edu").orElse(null);
        User luke = userRepository.findByEmailIgnoreCase("luke.levesque@university.edu").orElse(null);

        if (reese != null) {
            Ticket t1 = helpDeskSystem.submitTicket(reese, "Eduroam Wi-Fi Disconnection in Science Hall 302",
                    "Wi-Fi / Network",
                    "Laptops across Science Hall Room 302 frequently drop connections from the 'eduroam' network during the 10:00 AM lecture. Devices receive an IP self-assigned warning (169.254.x.x) indicating DHCP lease exhaustion from the ceiling AP-SH-302.",
                    Priority.HIGH);
            ticketRepository.save(t1);

            Ticket t2 = helpDeskSystem.submitTicket(reese, "Canvas CS301 Assignment Submission Sync Glitch",
                    "Software & Licensing",
                    "Submitted CS301 lab zip; Canvas shows spinning progress bar and 504 gateway timeout.",
                    Priority.MEDIUM);
            if (luke != null) {
                t2.setStatus(Status.IN_PROGRESS);
                t2.setAssignedTo(luke);
            }
            ticketRepository.save(t2);

            Ticket tClosed1 = helpDeskSystem.submitTicket(reese, "Library Mac Workstation #14 Display HDMI flickering",
                    "Hardware / Peripherals",
                    "Second external display exhibits intermittent black screen artifacts during high GPU load.",
                    Priority.LOW);
            if (luke != null) {
                tClosed1.setStatus(Status.CLOSED);
                tClosed1.setAssignedTo(luke);
                tClosed1.setResolutionNote("Swapped faulty USB-C to HDMI adapter dongle with verified Belkin unit; display stable.");
            }
            ticketRepository.save(tClosed1);
        }

        if (elena != null) {
            Ticket t3 = helpDeskSystem.submitTicket(elena, "Auditorium C Projector HDMI Sync Issue Before CS204 Lecture",
                    "Classroom Tech / AV",
                    "The overhead digital laser projector displays intermittent pink color hue and drops signal every 3 minutes when connected to lectern HDMI.",
                    Priority.HIGH);
            ticketRepository.save(t3);

            Ticket t4 = helpDeskSystem.submitTicket(elena, "Matlab Lab License Concurrent Seat Verification (Lab 4B)",
                    "Software & Licensing",
                    "Matlab concurrent seat license server returns Connection Refused on port 27000 for student workstations.",
                    Priority.MEDIUM);
            if (luke != null) {
                t4.setStatus(Status.IN_PROGRESS);
                t4.setAssignedTo(luke);
            }
            ticketRepository.save(t4);

            Ticket tClosed2 = helpDeskSystem.submitTicket(elena, "Auditorium B Crestron audio feed mute failure",
                    "Classroom Tech / AV",
                    "Lectern microphone output distorted on main hall ceiling line array.",
                    Priority.HIGH);
            if (luke != null) {
                tClosed2.setStatus(Status.CLOSED);
                tClosed2.setAssignedTo(luke);
                tClosed2.setResolutionNote("Power cycled the Dante DSP matrix unit in rack cabinet A4 and reset XLR preamp gain.");
            }
            ticketRepository.save(tClosed2);
        }

        if (sam != null) {
            Ticket t5 = helpDeskSystem.submitTicket(sam, "Network", "Cannot connect to RooseveltSecure Wi-Fi in Aud 401", Priority.HIGH);
            ticketRepository.save(t5);
        }

        if (rivera != null) {
            Ticket t6 = helpDeskSystem.submitTicket(rivera, "Hardware", "Projector bulb in Gage Hall 210 is flickering", Priority.LOW);
            ticketRepository.save(t6);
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

    public User getUserByEmail(String email) {
        if (email == null) return null;
        return userRepository.findByEmailIgnoreCase(email.trim()).orElse(null);
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    // ================= TICKET ACTIONS =================

    @Transactional
    public synchronized Ticket submitTicket(User requester, String category, String description, Priority priority) {
        return submitTicket(requester, category, category, description, priority);
    }

    @Transactional
    public synchronized Ticket submitTicket(User requester, String title, String category, String description, Priority priority) {
        // Enforces existing validation rules, assigns submissionOrder, and enqueues into PriorityQueue
        Ticket ticket = helpDeskSystem.submitTicket(requester, title, category, description, priority);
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
