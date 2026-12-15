package com.coworkhub.repository;

import com.coworkhub.domain.BookingItem;
import com.coworkhub.domain.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;

public interface BookingItemRepository extends JpaRepository<BookingItem, Long> {

    boolean existsByServiceId(Long serviceId);

    @Query("""
            select count(i) > 0 from BookingItem i
            where i.service.id = :serviceId
              and i.booking.status in :statuses
              and i.booking.endTime > :now
            """)
    boolean existsActiveFutureByServiceId(@Param("serviceId") Long serviceId,
                                          @Param("statuses") Collection<BookingStatus> statuses,
                                          @Param("now") LocalDateTime now);
}
