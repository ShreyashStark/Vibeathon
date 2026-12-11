package com.stark.backend.service;

import com.stark.backend.dto.restaurant.ReservationResponse;
import com.stark.backend.dto.restaurant.WaitlistRequest;
import com.stark.backend.dto.restaurant.WaitlistResponse;
import com.stark.backend.entity.BookingSource;
import com.stark.backend.entity.Reservation;
import com.stark.backend.entity.ReservationStatus;
import com.stark.backend.entity.RestaurantTable;
import com.stark.backend.entity.TableStatus;
import com.stark.backend.entity.UserRole;
import com.stark.backend.entity.WaitingList;
import com.stark.backend.entity.WaitlistStatus;
import com.stark.backend.repository.ReservationRepository;
import com.stark.backend.repository.RestaurantTableRepository;
import com.stark.backend.repository.StaffRepository;
import com.stark.backend.repository.WaitingListRepository;
import com.stark.backend.security.AuthActor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class WaitlistService {

    private final WaitingListRepository waitlistRepository;
    private final TableAllocationService allocationService;
    private final RestaurantTableRepository tableRepository;
    private final ReservationRepository reservationRepository;
    private final StaffRepository staffRepository;

    public WaitlistService(
            WaitingListRepository waitlistRepository,
            TableAllocationService allocationService,
            RestaurantTableRepository tableRepository,
            ReservationRepository reservationRepository,
            StaffRepository staffRepository) {
        this.waitlistRepository = waitlistRepository;
        this.allocationService = allocationService;
        this.tableRepository = tableRepository;
        this.reservationRepository = reservationRepository;
        this.staffRepository = staffRepository;
    }

    @Transactional(readOnly = true)
    public List<WaitlistResponse> listWaiting() {
        return waitlistRepository.findByStatusOrderByQueuePositionAscIdAsc(WaitlistStatus.WAITING).stream()
                .map(WaitlistResponse::from)
                .collect(Collectors.toList());
    }

    @Transactional
    public WaitlistResponse add(WaitlistRequest request) {
        if (waitlistRepository.existsByGuestPhoneAndStatus(request.getPhone().trim(), WaitlistStatus.WAITING)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This phone number is already on the waiting list");
        }
        LocalDateTime now = LocalDateTime.now();
        WaitingList entry = new WaitingList();
        entry.setGuestName(request.getCustomerName().trim());
        entry.setGuestPhone(request.getPhone().trim());
        entry.setGuestCount(request.getGuestCount());
        entry.setArrivalTime(now);
        entry.setRequestedDate(now.toLocalDate());
        entry.setRequestedStartTime(now.toLocalTime());
        entry.setStatus(WaitlistStatus.WAITING);
        entry.setQueuePosition(waitlistRepository.maxQueuePosition(WaitlistStatus.WAITING) + 1);
        return WaitlistResponse.from(waitlistRepository.save(entry));
    }

    @Transactional
    public ReservationResponse assignTable(Long waitlistId, AuthActor actor) {
        WaitingList entry = waitlistRepository.findById(waitlistId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Waitlist entry not found"));
        if (entry.getStatus() != WaitlistStatus.WAITING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Customer is not waiting anymore");
        }

        enforceFifo(entry);

        LocalDate today = LocalDate.now();
        LocalTime now = LocalTime.now();
        LocalTime end = now.plusHours(2);
        if (!end.isAfter(now)) {
            end = LocalTime.of(23, 59);
        }
        Optional<RestaurantTable> table = allocationService.findBestTable(
                entry.getGuestCount(), today, now, end, null);

        if (table.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No suitable table available right now");
        }

        RestaurantTable chosen = tableRepository.lockById(table.get().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Table not found"));
        allocationService.assertTableAssignable(chosen.getId(), entry.getGuestCount(), today, now, end, null);
        Reservation reservation = new Reservation();
        reservation.setGuestName(entry.getGuestName());
        reservation.setGuestPhone(entry.getGuestPhone());
        reservation.setGuestCount(entry.getGuestCount());
        reservation.setReservationDate(today);
        reservation.setStartTime(now);
        reservation.setEndTime(end);
        reservation.setTable(chosen);
        reservation.setCustomer(entry.getCustomer());
        reservation.setBookingSource(BookingSource.WALK_IN);
        reservation.setStatus(ReservationStatus.SEATED);
        if (actor != null && (actor.getRole() == UserRole.STAFF || actor.getRole() == UserRole.ADMIN)) {
            reservation.setAssignedBy(staffRepository.getReferenceById(actor.getId()));
        }
        chosen.setStatus(TableStatus.OCCUPIED);
        tableRepository.save(chosen);
        reservationRepository.save(reservation);

        entry.setStatus(WaitlistStatus.SEATED);
        waitlistRepository.save(entry);
        compactQueue();
        return ReservationResponse.from(reservation);
    }

    @Transactional
    public WaitlistResponse cancel(Long waitlistId) {
        WaitingList entry = waitlistRepository.findById(waitlistId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Waitlist entry not found"));
        if (entry.getStatus() != WaitlistStatus.WAITING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only waiting guests can be removed");
        }
        entry.setStatus(WaitlistStatus.CANCELLED);
        waitlistRepository.save(entry);
        compactQueue();
        return WaitlistResponse.from(entry);
    }

    private void enforceFifo(WaitingList entry) {
        List<WaitingList> waiting = waitlistRepository.findByStatusOrderByQueuePositionAscIdAsc(WaitlistStatus.WAITING);
        LinkedList<Long> queue = allocationService.fifoWaitlistIds(
                waiting.stream().map(WaitingList::getId).collect(Collectors.toList()));
        if (!queue.isEmpty() && !queue.peekFirst().equals(entry.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Serve the earliest waiting customer first (FIFO)");
        }
    }

    private void compactQueue() {
        List<WaitingList> waiting = waitlistRepository.findByStatusOrderByQueuePositionAscIdAsc(WaitlistStatus.WAITING);
        int position = 1;
        for (WaitingList row : waiting) {
            row.setQueuePosition(position++);
        }
    }
}
