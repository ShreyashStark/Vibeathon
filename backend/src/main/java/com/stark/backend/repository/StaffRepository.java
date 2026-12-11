package com.stark.backend.repository;

import com.stark.backend.entity.Staff;
import com.stark.backend.entity.StaffRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StaffRepository extends JpaRepository<Staff, Long> {

    Optional<Staff> findByEmail(String email);

    boolean existsByEmail(String email);

    long countByRole(StaffRole role);
}
