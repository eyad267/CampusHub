package com.campushub.service;

import com.campushub.exception.BookingAccessDeniedException;
import com.campushub.exception.ResourceNotFoundException;
import com.campushub.model.Ticket;
import com.campushub.model.User;
import com.campushub.repository.TicketRepository;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import java.io.ByteArrayOutputStream;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class TicketService {

    private final TicketRepository ticketRepository;

    public TicketService(TicketRepository ticketRepository) {
        this.ticketRepository = ticketRepository;
    }

    public List<Ticket> ticketsForStudent(User student) {
        return ticketRepository.findByStudentIdOrderByIdDesc(student.getId());
    }

    public List<Ticket> ticketsForBooking(Long bookingId) {
        return ticketRepository.findByBookingIdOrderByIdAsc(bookingId);
    }

    public Ticket getTicketForOwner(String code, User student) {
        Ticket ticket = ticketRepository.findByTicketCodeIgnoreCase(code == null ? "" : code.trim())
                .orElseThrow(() -> new ResourceNotFoundException("No ticket found with code: " + code));
        if (student == null || !ticket.getStudentId().equals(student.getId())) {
            throw new BookingAccessDeniedException("You do not have permission to view this ticket.");
        }
        return ticket;
    }

    public byte[] qrPng(Ticket ticket, int size) {
        try {
            BitMatrix matrix = new QRCodeWriter().encode(ticket.getQrCode(), BarcodeFormat.QR_CODE, size, size);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", out);
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Could not render the QR code.", ex);
        }
    }
}
