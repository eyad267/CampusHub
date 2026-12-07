package com.campushub.repository;

import com.campushub.model.Booking;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    @Query("""
            SELECT b FROM Booking b
            JOIN FETCH b.event
            JOIN FETCH b.student
            WHERE UPPER(b.bookingReference) = UPPER(:bookingReference)
            """)
    Optional<Booking> findByBookingReferenceWithEventAndUser(
            @Param("bookingReference") String bookingReference);

    @Query("""
            SELECT b FROM Booking b
            JOIN FETCH b.event
            JOIN FETCH b.student
            WHERE b.student.id = :userId
            ORDER BY b.createdAt DESC, b.id DESC
            """)
    List<Booking> findByUserIdWithEvent(@Param("userId") Long userId);

    boolean existsByEventId(Long eventId);

    long countByEventId(Long eventId);

    long countByBookingStatus(String bookingStatus);

    @Query("SELECT COALESCE(SUM(b.numberOfTickets), 0) FROM Booking b WHERE b.bookingStatus = :status")
    Long sumTicketsByStatus(@Param("status") String status);

    @Query("SELECT COUNT(b) FROM Booking b WHERE b.createdAt >= :from")
    long countCreatedSince(@Param("from") LocalDateTime from);

    @Query("""
            SELECT b FROM Booking b
            JOIN FETCH b.event
            JOIN FETCH b.student
            ORDER BY b.createdAt DESC, b.id DESC
            """)
    List<Booking> findAllWithDetails(Pageable pageable);

    @Query("""
            SELECT b FROM Booking b
            JOIN FETCH b.event
            JOIN FETCH b.student
            WHERE b.bookingStatus IN :statuses
              AND (:eventId IS NULL OR b.event.id = :eventId)
              AND (:query = '' OR :query IS NULL
                   OR LOWER(b.student.fullName) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(b.student.email) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(b.bookingReference) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(b.event.title) LIKE LOWER(CONCAT('%', :query, '%')))
            ORDER BY b.createdAt DESC, b.id DESC
            """)
    List<Booking> searchForAdmin(
            @Param("statuses") List<String> statuses,
            @Param("eventId") Long eventId,
            @Param("query") String query);

    @Query("SELECT b.event.id, b.bookingStatus, b.numberOfTickets, b.totalAmount FROM Booking b")
    List<Object[]> bookingFacts();

    @Query("""
            SELECT b.event.id, b.event.title, SUM(b.numberOfTickets), SUM(b.totalAmount)
            FROM Booking b
            WHERE b.bookingStatus = 'confirmed'
            GROUP BY b.event.id, b.event.title
            ORDER BY SUM(b.totalAmount) DESC, SUM(b.numberOfTickets) DESC
            """)
    List<Object[]> revenueByEvent(Pageable pageable);
}
