package com.stark.backend.service;

import com.stark.backend.dto.LoginRequest;
import com.stark.backend.dto.RegisterRequest;
import com.stark.backend.entity.Customer;
import com.stark.backend.entity.Staff;
import com.stark.backend.entity.StaffRole;
import com.stark.backend.entity.UserRole;
import com.stark.backend.repository.CustomerRepository;
import com.stark.backend.repository.StaffRepository;
import com.stark.backend.security.AuthActor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;

/**
 * Customer registration is public. Staff and admin accounts are created only by an administrator,
 * except for the one-time bootstrap used when no administrator exists yet.
 */
@Service
public class AccountService {

    private final CustomerRepository customerRepository;
    private final StaffRepository staffRepository;
    private final PasswordEncoder passwordEncoder;
    private final String dummyPasswordHash;

    public AccountService(
            CustomerRepository customerRepository,
            StaffRepository staffRepository,
            PasswordEncoder passwordEncoder) {
        this.customerRepository = customerRepository;
        this.staffRepository = staffRepository;
        this.passwordEncoder = passwordEncoder;
        this.dummyPasswordHash = passwordEncoder.encode("not-a-real-user");
    }

    @Transactional
    public AuthActor registerCustomer(RegisterRequest request) {
        if (request.getRole() == UserRole.STAFF || request.getRole() == UserRole.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Staff accounts are created by an administrator");
        }
        return saveCustomer(request);
    }

    /**
     * Creates the first administrator. Refuses once any administrator already exists.
     */
    @Transactional
    public AuthActor bootstrapAdmin(RegisterRequest request) {
        if (staffRepository.countByRole(StaffRole.ADMIN) > 0) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "An administrator already exists");
        }
        return saveStaff(request, StaffRole.ADMIN);
    }

    @Transactional
    public AuthActor createStaff(RegisterRequest request) {
        UserRole requested = request.getRole() == null ? UserRole.STAFF : request.getRole();
        if (requested == UserRole.CUSTOMER) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Use customer registration for guest accounts");
        }
        StaffRole role = requested == UserRole.ADMIN ? StaffRole.ADMIN : StaffRole.STAFF;
        return saveStaff(request, role);
    }

    public AuthActor login(LoginRequest request) {
        String email = normalizeEmail(request.getEmail());
        String kind = request.getAccountType() == null
                ? ""
                : request.getAccountType().trim().toUpperCase(Locale.ROOT);
        if ("CUSTOMER".equals(kind)) {
            return loginAs(email, request.getPassword(), true);
        }
        if ("STAFF".equals(kind) || "ADMIN".equals(kind)) {
            return loginAs(email, request.getPassword(), false);
        }
        if (!kind.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Account type must be CUSTOMER or STAFF");
        }
        return loginAs(email, request.getPassword(), true);
    }

    /**
     * An email belongs to only one table. If the chosen type has no row,
     * try the other table so a staff member is not rejected for leaving
     * the form on Customer.
     */
    private AuthActor loginAs(String email, String password, boolean customerFirst) {
        boolean customer = customerRepository.findByEmail(email).isPresent();
        boolean staff = staffRepository.findByEmail(email).isPresent();
        if (customerFirst) {
            if (customer) {
                return requireCustomer(email, password);
            }
            return requireStaff(email, password);
        }
        if (staff) {
            return requireStaff(email, password);
        }
        return requireCustomer(email, password);
    }

    private AuthActor saveCustomer(RegisterRequest request) {
        String email = normalizeEmail(request.getEmail());
        assertPassword(request);
        assertEmailFree(email);
        Customer customer = new Customer();
        customer.setFullName(request.getFullName().trim());
        customer.setEmail(email);
        customer.setPhone(request.getPhone().trim());
        customer.setPassword(passwordEncoder.encode(request.getPassword()));
        return AuthActor.fromCustomer(customerRepository.save(customer));
    }

    private AuthActor saveStaff(RegisterRequest request, StaffRole role) {
        String email = normalizeEmail(request.getEmail());
        assertPassword(request);
        assertEmailFree(email);
        Staff staff = new Staff();
        staff.setFullName(request.getFullName().trim());
        staff.setEmail(email);
        staff.setPhone(request.getPhone().trim());
        staff.setRole(role);
        staff.setActive(true);
        staff.setPassword(passwordEncoder.encode(request.getPassword()));
        return AuthActor.fromStaff(staffRepository.save(staff));
    }

    private AuthActor requireCustomer(String email, String password) {
        Customer customer = customerRepository.findByEmail(email).orElse(null);
        if (customer == null || !passwordEncoder.matches(password, customer.getPassword())) {
            passwordEncoder.matches(password, dummyPasswordHash);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }
        return AuthActor.fromCustomer(customer);
    }

    private AuthActor requireStaff(String email, String password) {
        Staff staff = staffRepository.findByEmail(email).orElse(null);
        if (staff == null || !passwordEncoder.matches(password, staff.getPassword())) {
            passwordEncoder.matches(password, dummyPasswordHash);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }
        if (!staff.isActive()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This staff account is disabled");
        }
        return AuthActor.fromStaff(staff);
    }

    private void assertPassword(RegisterRequest request) {
        String password = request.getPassword();
        if (password.length() < 8 || !password.matches(".*[A-Za-z].*") || !password.matches(".*\\d.*")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Use at least 8 characters, including a letter and a number.");
        }
        if (!password.equals(request.getConfirmPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password and confirm password do not match.");
        }
    }

    private void assertEmailFree(String email) {
        if (customerRepository.existsByEmail(email) || staffRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists");
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
