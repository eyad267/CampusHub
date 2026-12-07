package com.campushub.repository;

import com.campushub.model.User;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByStudentIdNumberIgnoreCase(String studentIdNumber);

    long countByRole(String role);

    @Query("""
            SELECT u.id, u.fullName, u.email, u.studentIdNumber, u.role, u.createdAt,
                   COUNT(b.id),
                   SUM(CASE WHEN b.bookingStatus = 'confirmed' THEN b.numberOfTickets ELSE 0 END),
                   SUM(CASE WHEN b.bookingStatus = 'confirmed' THEN b.totalAmount ELSE 0 END)
            FROM User u
            LEFT JOIN Booking b ON b.student = u
            GROUP BY u.id, u.fullName, u.email, u.studentIdNumber, u.role, u.createdAt
            ORDER BY u.createdAt DESC
            """)
    List<Object[]> bookingSummaryPerUser();
}
