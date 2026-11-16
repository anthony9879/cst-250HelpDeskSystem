package helpdesk.repository;

import helpdesk.Priority;
import helpdesk.Status;
import helpdesk.Ticket;
import helpdesk.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TicketRepository extends JpaRepository<Ticket, Integer> {

    List<Ticket> findBySubmittedBy(User submittedBy);

    List<Ticket> findByStatus(Status status);

    List<Ticket> findByCategoryIgnoreCase(String category);

    long countByStatus(Status status);

    @Query("SELECT COALESCE(MAX(t.submissionOrder), 0) FROM Ticket t")
    int findMaxSubmissionOrder();
}
