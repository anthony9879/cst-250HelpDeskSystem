package helpdesk;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;

/**
 * A person who logs into the help desk.
 * Can be a REQUESTER (student or faculty) or STAFF.
 *
 * Persisted in the PostgreSQL 'users' table.
 */
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_id")
    private int userID;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash")
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String passwordHash;

    /**
     * Protected no-arg constructor required by JPA.
     */
    protected User() {
    }

    /**
     * Original constructor from console application.
     */
    public User(int userID, String name, Role role, String email) {
        this.userID = userID;
        this.name = name;
        this.role = role;
        this.email = email;
    }

    /**
     * Full constructor including password hash for secure authentication.
     */
    public User(int userID, String name, Role role, String email, String passwordHash) {
        this.userID = userID;
        this.name = name;
        this.role = role;
        this.email = email;
        this.passwordHash = passwordHash;
    }

    // ---------- Getters ----------

    public int getUserID() {
        return userID;
    }

    public String getName() {
        return name;
    }

    public Role getRole() {
        return role;
    }

    public String getEmail() {
        return email;
    }

    @JsonIgnore
    public String getPasswordHash() {
        return passwordHash;
    }

    // ---------- Setters ----------

    public void setUserID(int userID) {
        this.userID = userID;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    /**
     * Quick check used for permission rules.
     * Example: only staff can process or close tickets.
     */
    public boolean isStaff() {
        return role == Role.STAFF;
    }

    @Override
    public String toString() {
        // Example: "#2 Jordan Lee (STAFF)"
        return "#" + userID + " " + name + " (" + role + ")";
    }
}
