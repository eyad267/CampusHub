package com.campushub.repository;

import com.campushub.model.Event;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EventRepository extends JpaRepository<Event, Long> {

    @Query("""
            SELECT e FROM Event e
            WHERE e.eventStatus = 'published'
              AND (:category IS NULL OR :category = '' OR LOWER(e.categoryRef.name) = LOWER(:category))
              AND (:query IS NULL OR :query = ''
                   OR LOWER(e.title) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(e.description) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(e.venueRef.name) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(e.admin.fullName) LIKE LOWER(CONCAT('%', :query, '%')))
            ORDER BY e.eventDate ASC, e.startTime ASC
            """)
    List<Event> searchPublished(@Param("query") String query, @Param("category") String category);

    @Query("""
            SELECT e FROM Event e
            WHERE (:query IS NULL OR :query = ''
                   OR LOWER(e.title) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(e.categoryRef.name) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(e.venueRef.name) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(e.eventStatus) LIKE LOWER(CONCAT('%', :query, '%')))
            ORDER BY e.eventDate DESC, e.startTime DESC
            """)
    List<Event> searchAll(@Param("query") String query);

    @Query("""
            SELECT e FROM Event e
            WHERE e.eventStatus = 'published'
              AND (e.eventDate > :today OR (e.eventDate = :today AND e.startTime > :time))
            ORDER BY e.eventDate ASC, e.startTime ASC
            """)
    List<Event> findUpcoming(@Param("today") LocalDate today, @Param("time") LocalTime time, Pageable pageable);

    @Query("""
            SELECT COUNT(e) FROM Event e
            WHERE e.eventStatus = 'published'
              AND (e.eventDate > :today OR (e.eventDate = :today AND e.startTime > :time))
            """)
    long countUpcoming(@Param("today") LocalDate today, @Param("time") LocalTime time);

    @Query("SELECT COALESCE(SUM(e.availableCapacity), 0) FROM Event e WHERE e.eventStatus = 'published'")
    int sumAvailableTickets();

    @Query("SELECT COUNT(e) FROM Event e WHERE e.eventStatus = 'published'")
    long countPublished();

    @Query("""
            SELECT e FROM Event e
            WHERE e.eventStatus = 'published'
              AND (e.eventDate > :today OR (e.eventDate = :today AND e.startTime > :time))
              AND e.availableCapacity > 0
              AND e.availableCapacity <= :threshold
            ORDER BY e.availableCapacity ASC, e.eventDate ASC
            """)
    List<Event> findLowStock(
            @Param("today") LocalDate today,
            @Param("time") LocalTime time,
            @Param("threshold") int threshold);
}
