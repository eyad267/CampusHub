package com.campushub.repository;

import com.campushub.model.Ticket;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    List<Ticket> findByStudentIdOrderByIdDesc(Long studentId);

    List<Ticket> findByBookingIdOrderByIdAsc(Long bookingId);

    Optional<Ticket> findByTicketCodeIgnoreCase(String ticketCode);
}
