package com.campushub.service;

import com.campushub.dto.EventForm;
import com.campushub.exception.ResourceNotFoundException;
import com.campushub.exception.ValidationException;
import com.campushub.model.Category;
import com.campushub.model.Event;
import com.campushub.model.User;
import com.campushub.model.Venue;
import com.campushub.repository.BookingRepository;
import com.campushub.repository.CategoryRepository;
import com.campushub.repository.EventRepository;
import com.campushub.repository.VenueRepository;
import com.campushub.validator.EventValidator;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class EventService {

    private final EventRepository eventRepository;
    private final BookingRepository bookingRepository;
    private final CategoryRepository categoryRepository;
    private final VenueRepository venueRepository;
    private final EventValidator eventValidator;

    public EventService(
            EventRepository eventRepository,
            BookingRepository bookingRepository,
            CategoryRepository categoryRepository,
            VenueRepository venueRepository,
            EventValidator eventValidator) {
        this.eventRepository = eventRepository;
        this.bookingRepository = bookingRepository;
        this.categoryRepository = categoryRepository;
        this.venueRepository = venueRepository;
        this.eventValidator = eventValidator;
    }

    public List<Event> getFeaturedEvents() {
        return eventRepository.findUpcoming(LocalDate.now(), LocalTime.now(), PageRequest.of(0, 4));
    }

    public List<Event> searchEvents(String query, String category) {
        return eventRepository.searchPublished(clean(query), clean(category));
    }

    public List<Event> searchCatalogue(String query, String category, String priceFilter, String sort) {
        List<Event> matches = new ArrayList<>(searchEvents(query, category));

        String price = priceFilter == null ? "all" : priceFilter.trim().toLowerCase();
        if ("free".equals(price)) {
            matches.removeIf(event -> !event.isFree());
        } else if ("paid".equals(price)) {
            matches.removeIf(Event::isFree);
        }

        String order = sort == null ? "date" : sort.trim().toLowerCase();
        switch (order) {
            case "price" -> matches.sort(Comparator.comparing(
                    Event::getTicketPrice, Comparator.nullsLast(Comparator.naturalOrder())));
            case "seats" -> matches.sort(Comparator.comparingInt(Event::getAvailableTickets).reversed());
            case "newest" -> matches.sort(Comparator.comparing(Event::getId, Comparator.nullsLast(Comparator.reverseOrder())));
            default -> matches.sort(Comparator.comparing(
                    Event::getEventDateTime, Comparator.nullsLast(Comparator.naturalOrder())));
        }
        return matches;
    }

    public List<String> getAllCategories() {
        return categoryRepository.findAllByOrderByNameAsc().stream().map(Category::getName).toList();
    }

    public List<String> getAllVenueNames() {
        return venueRepository.findAllByOrderByNameAsc().stream().map(Venue::getLabel).toList();
    }

    public Event getEventById(Long id) {
        return eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with ID: " + id));
    }

    public Event getVisibleEvent(Long id, boolean isAdmin) {
        Event event = getEventById(id);
        if (event.isDraft() && !isAdmin) {
            throw new ResourceNotFoundException("Event not found with ID: " + id);
        }
        return event;
    }

    public long countEvents() {
        return eventRepository.countPublished();
    }

    public long countUpcomingEvents() {
        return eventRepository.countUpcoming(LocalDate.now(), LocalTime.now());
    }

    public int countTotalAvailableTickets() {
        return eventRepository.sumAvailableTickets();
    }

    public List<Event> getAllEvents() {
        return eventRepository.searchAll("");
    }

    public List<Event> searchForAdmin(String query) {
        return eventRepository.searchAll(clean(query));
    }

    public int ticketsSold(Event event) {
        if (event == null) {
            return 0;
        }
        return Math.max(0, event.getTotalCapacity() - event.getAvailableCapacity());
    }

    @Transactional
    public Event createEvent(EventForm form, User admin) {
        if (admin == null || !admin.isAdmin()) {
            throw new ValidationException("Only administrators can create events.");
        }
        Map<String, String> errors = eventValidator.validate(form, true, 0);
        Event event = new Event();
        event.setAdmin(admin);
        applyForm(event, form, errors);
        if (!errors.isEmpty()) {
            throw new ValidationException("Please correct the highlighted fields below.", errors);
        }
        return save(event);
    }

    @Transactional
    public Event updateEvent(Long id, EventForm form) {
        Event event = getEventById(id);
        int sold = ticketsSold(event);
        Map<String, String> errors = eventValidator.validate(form, false, sold);
        applyForm(event, form, errors);
        if (!errors.isEmpty()) {
            throw new ValidationException("Please correct the highlighted fields below.", errors);
        }
        return save(event);
    }

    @Transactional
    public void deleteEvent(Long id) {
        Event event = getEventById(id);
        long bookings = bookingRepository.countByEventId(id);
        if (bookings > 0) {
            throw new ValidationException("This event has " + bookings
                    + " booking(s). Cancel the event instead: that refunds the bookings and keeps the sales history.");
        }
        eventRepository.delete(event);
    }

    private Event save(Event event) {
        try {
            return eventRepository.saveAndFlush(event);
        } catch (DataAccessException ex) {
            Throwable root = ex.getMostSpecificCause();
            throw new ValidationException(root == null ? "The event could not be saved." : root.getMessage());
        }
    }

    private void applyForm(Event event, EventForm form, Map<String, String> errors) {
        if (form == null) {
            return;
        }
        event.setTitle(form.getTitle().trim());
        event.setDescription(form.getDescription().trim());

        Map<String, String> lookup = new LinkedHashMap<>();
        Category category = categoryRepository.findByNameIgnoreCase(form.getCategory().trim()).orElse(null);
        if (category == null && !errors.containsKey("category")) {
            lookup.put("category", "Unknown category. Choose one of: " + String.join(", ", getAllCategories()) + ".");
        }
        String wanted = form.getVenue().trim();
        Venue venue = venueRepository.findAll().stream()
                .filter(v -> v.getLabel().equalsIgnoreCase(wanted) || v.getName().equalsIgnoreCase(wanted))
                .findFirst().orElse(null);
        if (venue == null && !errors.containsKey("venue")) {
            lookup.put("venue", "Unknown venue. Choose one of: " + String.join("; ", getAllVenueNames()) + ".");
        }
        if (venue != null && eventValidator.parseTotalTickets(form.getTotalTickets()) != null
                && eventValidator.parseTotalTickets(form.getTotalTickets()) > venue.getCapacity()
                && !errors.containsKey("totalTickets")) {
            lookup.put("totalTickets", "This venue holds only " + venue.getCapacity() + " people.");
        }
        errors.putAll(lookup);
        if (!errors.isEmpty()) {
            return;
        }

        event.setCategoryRef(category);
        event.setVenueRef(venue);

        LocalDateTime start = eventValidator.parseDateTime(form);
        event.setEventDate(start.toLocalDate());
        event.setStartTime(start.toLocalTime());
        LocalTime end = eventValidator.parseTime(form.getEndTime());
        if (end == null) {
            end = start.toLocalTime().plusHours(2);
            if (end.isBefore(start.toLocalTime()) || end.equals(start.toLocalTime())) {
                end = LocalTime.of(23, 59, 59);
            }
        }
        event.setEndTime(end);
        LocalDateTime deadline = eventValidator.parseDeadline(form);
        event.setRegistrationDeadline(deadline != null ? deadline : start.minusMinutes(15));
        event.setTicketPrice(eventValidator.parsePrice(form.getTicketPrice()));
        event.setTotalCapacity(eventValidator.parseTotalTickets(form.getTotalTickets()));
        String image = form.getEventImage() == null ? "" : form.getEventImage().trim();
        event.setEventImage(image.isEmpty() ? null : image);
        String status = form.getEventStatus() == null ? "" : form.getEventStatus().trim().toLowerCase();
        if (event.getId() == null || event.isDraft() || event.isPublished()) {
            event.setEventStatus(status.isEmpty() ? (event.getId() == null ? "published" : event.getEventStatus()) : status);
        }
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }
}
