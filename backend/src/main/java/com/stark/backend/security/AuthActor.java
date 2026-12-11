package com.stark.backend.security;

import com.stark.backend.entity.Customer;
import com.stark.backend.entity.Staff;
import com.stark.backend.entity.UserRole;

/**
 * The person behind a session token. This is not a database table.
 * Customer and staff ids live in different tables, so they are not interchangeable.
 */
public class AuthActor {

    private final Long id;
    private final String fullName;
    private final String email;
    private final String phone;
    private final UserRole role;
    private final boolean active;

    private AuthActor(Long id, String fullName, String email, String phone, UserRole role, boolean active) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.role = role;
        this.active = active;
    }

    public static AuthActor fromCustomer(Customer customer) {
        return new AuthActor(
                customer.getId(),
                customer.getFullName(),
                customer.getEmail(),
                customer.getPhone(),
                UserRole.CUSTOMER,
                true
        );
    }

    public static AuthActor fromStaff(Staff staff) {
        UserRole role = staff.getRole() == com.stark.backend.entity.StaffRole.ADMIN
                ? UserRole.ADMIN
                : UserRole.STAFF;
        return new AuthActor(
                staff.getId(),
                staff.getFullName(),
                staff.getEmail(),
                staff.getPhone(),
                role,
                staff.isActive()
        );
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public UserRole getRole() {
        return role;
    }

    public boolean isActive() {
        return active;
    }
}
