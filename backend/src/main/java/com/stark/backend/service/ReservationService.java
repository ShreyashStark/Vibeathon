package com.stark.backend.service;

import com.stark.backend.dto.restaurant.ReservationRequest;
import com.stark.backend.dto.restaurant.ReservationResponse;
import com.stark.backend.entity.BookingSource;
import com.stark.backend.entity.Customer;
import com.stark.backend.entity.Reservation;
import com.stark.backend.entity.ReservationStatus;
import com.stark.backend.entity.RestaurantTable;
import com.stark.backend.entity.Staff;
import com.stark.backend.entity.UserRole;
import com.stark.backend.repository.CustomerRepository;
import com.stark.backend.repository.ReservationRepository;
import com.stark.backend.repository.RestaurantTableRepository;
import com.stark.backend.repository.StaffRepository;
import com.stark.backend.security.AuthActor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ReservationService {

    private static final int DEFAULT_DURATION_MINUTES = 120;

    private final ReservationRepository reservationRepository;
    private final RestaurantTableRepository tableRepository;
    private final CustomerRepository customerRepository;
    private final StaffRepository staffRepository;
    private final TableAllocationService allocationService;
    private final RestaurantTableService tableService;

    public ReservationService(
            ReservationRepository reservationRepository,
            RestaurantTableRepository tableRepository,
            CustomerRepository customerRepository,
            StaffRepository staffRepository,
            TableAllocationService allocationService,
            RestaurantTableService tableService) {
        this.reservationRepository = reservationRepository;
        this.tableRepository = tableRepository;
        this.customerRepository = customerRepository;
        this.staffRepository = staffRepository;
        this.allocationService = allocationService;
        this.tableService = tableService;
    }

    @Transactional(readOnly = true)
    public List<ReservationResponse> listReservations(String query, LocalDate dateFilter) {
        return reservationRepository.findAllByOrderByReservationDateDescStartTimeDesc().stream()
                .filter(r -> dateFilter == null || r.getReservationDate().equals(dateFilter))
                .filter(r -> matchesQuery(r, query))
                .map(ReservationResponse::from)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<ReservationResponse> todaysReservations() {
        return reservationRepository.findByReservationDateOrderByStartTimeAsc(LocalDate.now()).stream()
                .map(ReservationResponse::from)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ReservationResponse getById(Long id) {
        return ReservationResponse.from(findOrThrow(id));
    }

    @Transactional
    public ReservationResponse create(ReservationRequest request, AuthActor actor) {
        LocalTime endTime = resolveEndTime(request);
        Reservation reservation = new Reservation();
        applyRequest(reservation, request, endTime);
        attachActor(reservation, actor);
        RestaurantRules.validateSchedule(request.getReservationDate(), request.getStartTime(), endTime, false);

        Optional<RestaurantTable> assigned = lockSuitableTable(request, endTime, null);
        if (assigned.isEmpty()) {
            ReservationResponse response = savePendingWithoutTable(reservation);
            response.setWaitlistSuggested(true);
            return response;
        }

        RestaurantTable table = assigned.get();
        reservation.setTable(table);
        reservation.setStatus(ReservationStatus.CONFIRMED);
        tableService.markReservedIfAvailable(table);
        return ReservationResponse.from(reservationRepository.save(reservation));
    }

    @Transactional
    public ReservationResponse update(Long id, ReservationRequest request, AuthActor actor) {
        Reservation reservation = findOrThrow(id);
        assertCustomerOwns(reservation, actor);
        if (isClosed(reservation.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cannot edit a closed reservation");
        }

        RestaurantTable previousTable = reservation.getTable();
        LocalTime endTime = resolveEndTime(request);
        boolean sameSlot = reservation.getReservationDate().equals(request.getReservationDate())
                && reservation.getStartTime().equals(request.getStartTime());
        RestaurantRules.validateSchedule(
                request.getReservationDate(), request.getStartTime(), endTime, sameSlot);
        applyRequest(reservation, request, endTime);

        if (request.getTableId() != null) {
            RestaurantTable table = lockAssignable(
                    request.getTableId(),
                    request.getGuestCount(),
                    request.getReservationDate(),
                    request.getStartTime(),
                    endTime,
                    id);
            reservation.setTable(table);
            tableService.markReservedIfAvailable(table);
        } else if (request.isAutoAssign()) {
            Optional<RestaurantTable> assigned = lockBest(
                    request.getGuestCount(),
                    request.getReservationDate(),
                    request.getStartTime(),
                    endTime,
                    id);
            if (assigned.isEmpty()) {
                reservation.setTable(null);
                reservation.setStatus(ReservationStatus.PENDING);
                ReservationResponse response = ReservationResponse.from(reservationRepository.save(reservation));
                response.setWaitlistSuggested(true);
                if (previousTable != null) {
                    tableService.refreshTableStatusAfterCancel(previousTable);
                }
                return response;
            }
            reservation.setTable(assigned.get());
            tableService.markReservedIfAvailable(assigned.get());
        }

        if (previousTable != null && reservation.getTable() != null
                && !previousTable.getId().equals(reservation.getTable().getId())) {
            tableService.refreshTableStatusAfterCancel(previousTable);
        }

        if (reservation.getStatus() == ReservationStatus.PENDING && reservation.getTable() != null) {
            reservation.setStatus(ReservationStatus.CONFIRMED);
        }

        return ReservationResponse.from(reservationRepository.save(reservation));
    }

    @Transactional
    public ReservationResponse cancel(Long id, AuthActor actor) {
        Reservation reservation = findOrThrow(id);
        assertCustomerOwns(reservation, actor);
        if (reservation.getStatus() == ReservationStatus.SEATED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Checkout guests before cancelling");
        }
        reservation.setStatus(ReservationStatus.CANCELLED);
        RestaurantTable table = reservation.getTable();
        reservationRepository.save(reservation);
        if (table != null) {
            tableService.refreshTableStatusAfterCancel(table);
        }
        return ReservationResponse.from(reservation);
    }

    @Transactional(readOnly = true)
    public List<ReservationResponse> mine(AuthActor actor) {
        if (actor == null || actor.getRole() != UserRole.CUSTOMER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only a customer can view their own reservations");
        }
        return reservationRepository.findByCustomer_IdOrderByReservationDateDescStartTimeDesc(actor.getId()).stream()
                .map(ReservationResponse::from)
                .collect(Collectors.toList());
    }

    private void assertCustomerOwns(Reservation reservation, AuthActor actor) {
        if (actor == null || actor.getRole() != UserRole.CUSTOMER) {
            return;
        }
        if (reservation.getCustomer() == null || !reservation.getCustomer().getId().equals(actor.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only change your own reservations");
        }
        if (reservation.getStatus() == ReservationStatus.SEATED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ask staff to check you out before changing this reservation");
        }
    }

    private Optional<RestaurantTable> lockSuitableTable(ReservationRequest request, LocalTime endTime, Long excludeId) {
        if (request.getTableId() != null) {
            return Optional.of(lockAssignable(
                    request.getTableId(),
                    request.getGuestCount(),
                    request.getReservationDate(),
                    request.getStartTime(),
                    endTime,
                    excludeId));
        }
        if (request.isAutoAssign()) {
            return lockBest(
                    request.getGuestCount(),
                    request.getReservationDate(),
                    request.getStartTime(),
                    endTime,
                    excludeId);
        }
        return Optional.empty();
    }

    private Optional<RestaurantTable> lockBest(
            int guestCount, java.time.LocalDate date, java.time.LocalTime start, LocalTime end, Long excludeId) {
        for (int attempt = 0; attempt < 4; attempt++) {
            Optional<RestaurantTable> best = allocationService.findBestTable(guestCount, date, start, end, excludeId);
            if (best.isEmpty()) {
                return Optional.empty();
            }
            try {
                return Optional.of(lockAssignable(best.get().getId(), guestCount, date, start, end, excludeId));
            } catch (ResponseStatusException ex) {
                if (ex.getStatusCode().value() != 409) {
                    throw ex;
                }
            }
        }
        return Optional.empty();
    }

    private RestaurantTable lockAssignable(
            Long tableId, int guestCount, java.time.LocalDate date,
            java.time.LocalTime start, LocalTime end, Long excludeId) {
        RestaurantTable locked = tableRepository.lockById(tableId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Table not found"));
        allocationService.assertTableAssignable(locked.getId(), guestCount, date, start, end, excludeId);
        return locked;
    }

    private ReservationResponse savePendingWithoutTable(Reservation reservation) {
        reservation.setTable(null);
        reservation.setStatus(ReservationStatus.PENDING);
        ReservationResponse response = ReservationResponse.from(reservationRepository.save(reservation));
        response.setWaitlistSuggested(true);
        return response;
    }

    private void applyRequest(Reservation reservation, ReservationRequest request, LocalTime endTime) {
        reservation.setGuestName(request.getCustomerName().trim());
        reservation.setGuestPhone(request.getPhone().trim());
        reservation.setGuestCount(request.getGuestCount());
        reservation.setReservationDate(request.getReservationDate());
        reservation.setStartTime(request.getStartTime());
        reservation.setEndTime(endTime);
        reservation.setSpecialRequests(request.getSpecialRequests());
    }

    private void attachActor(Reservation reservation, AuthActor actor) {
        if (actor != null && actor.getRole() == UserRole.CUSTOMER) {
            Customer customer = customerRepository.getReferenceById(actor.getId());
            reservation.setCustomer(customer);
            reservation.setBookingSource(BookingSource.ONLINE);
            if (reservation.getGuestName() == null || reservation.getGuestName().isBlank()) {
                reservation.setGuestName(actor.getFullName());
            }
            return;
        }
        reservation.setBookingSource(BookingSource.WALK_IN);
        if (actor != null && (actor.getRole() == UserRole.STAFF || actor.getRole() == UserRole.ADMIN)) {
            Staff staff = staffRepository.getReferenceById(actor.getId());
            reservation.setAssignedBy(staff);
        }
    }

    private boolean isClosed(ReservationStatus status) {
        return status == ReservationStatus.CANCELLED
                || status == ReservationStatus.COMPLETED
                || status == ReservationStatus.NO_SHOW;
    }

    private LocalTime resolveEndTime(ReservationRequest request) {
        if (request.getEndTime() != null) {
            if (!request.getEndTime().isAfter(request.getStartTime())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "End time must be after start time");
            }
            return request.getEndTime();
        }
        int minutes = request.getDurationMinutes() == null ? DEFAULT_DURATION_MINUTES : request.getDurationMinutes();
        return request.getStartTime().plusMinutes(minutes);
    }

    private Reservation findOrThrow(Long id) {
        return reservationRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reservation not found"));
    }

    private boolean matchesQuery(Reservation reservation, String query) {
        if (query == null || query.isBlank()) {
            return true;
        }
        String needle = query.toLowerCase(Locale.ROOT);
        return reservation.getGuestName().toLowerCase(Locale.ROOT).contains(needle)
                || reservation.getGuestPhone().contains(needle);
    }
}