package com.stark.backend.repository;

import com.stark.backend.entity.WaitingList;
import com.stark.backend.entity.WaitlistStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface WaitingListRepository extends JpaRepository<WaitingList, Long> {

    List<WaitingList> findByStatusOrderByQueuePositionAscIdAsc(WaitlistStatus status);

    long countByStatus(WaitlistStatus status);

    boolean existsByGuestPhoneAndStatus(String guestPhone, WaitlistStatus status);

    @Query("SELECT COALESCE(MAX(w.queuePosition), 0) FROM WaitingList w WHERE w.status = :status")
    int maxQueuePosition(@Param("status") WaitlistStatus status);
}
