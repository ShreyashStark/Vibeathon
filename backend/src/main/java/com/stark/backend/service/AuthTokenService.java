package com.stark.backend.service;

import com.stark.backend.entity.AuthSession;
import com.stark.backend.entity.UserRole;
import com.stark.backend.repository.AuthSessionRepository;
import com.stark.backend.repository.CustomerRepository;
import com.stark.backend.repository.StaffRepository;
import com.stark.backend.security.AuthActor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
public class AuthTokenService {

    private final AuthSessionRepository sessionRepository;
    private final CustomerRepository customerRepository;
    private final StaffRepository staffRepository;

    public AuthTokenService(
            AuthSessionRepository sessionRepository,
            CustomerRepository customerRepository,
            StaffRepository staffRepository) {
        this.sessionRepository = sessionRepository;
        this.customerRepository = customerRepository;
        this.staffRepository = staffRepository;
    }

    @Transactional
    public String issue(AuthActor actor) {
        AuthSession session = new AuthSession();
        if (actor.getRole() == UserRole.CUSTOMER) {
            session.setCustomer(customerRepository.getReferenceById(actor.getId()));
        } else {
            session.setStaff(staffRepository.getReferenceById(actor.getId()));
        }
        session.setToken(UUID.randomUUID().toString().replace("-", "")
                + UUID.randomUUID().toString().replace("-", "").substring(0, 16));
        session.setExpiresAt(Instant.now().plus(12, ChronoUnit.HOURS));
        return sessionRepository.save(session).getToken();
    }

    @Transactional(readOnly = true)
    public AuthActor requireActor(String token) {
        AuthSession session = sessionRepository.findByToken(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please log in"));
        if (session.getExpiresAt().isBefore(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Session expired. Please log in again");
        }
        if (session.getCustomer() != null) {
            return AuthActor.fromCustomer(session.getCustomer());
        }
        if (session.getStaff() != null) {
            if (!session.getStaff().isActive()) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "This staff account is disabled");
            }
            return AuthActor.fromStaff(session.getStaff());
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please log in");
    }

    @Transactional
    public void revoke(String token) {
        sessionRepository.deleteByToken(token);
    }
}
