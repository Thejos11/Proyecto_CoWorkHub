package com.coworkhub.repository;

import com.coworkhub.domain.Booking;
import com.coworkhub.domain.BookingStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    long countByRoomId(Long roomId);

    long countByMemberId(Long memberId);

    boolean existsByRoomId(Long roomId);

    boolean existsByMemberId(Long memberId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.id = :id")
    Optional<Booking> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            select count(b) > 0 from Booking b
            where b.room.id = :roomId
              and b.status in :statuses
              and b.endTime > :now
            """)
    boolean existsActiveFutureByRoomId(@Param("roomId") Long roomId,
                                       @Param("statuses") Collection<BookingStatus> statuses,
                                       @Param("now") LocalDateTime now);

    @Query("""
            select count(b) > 0 from Booking b
            where b.member.id = :memberId
              and b.status in :statuses
              and b.endTime > :now
            """)
    boolean existsActiveFutureByMemberId(@Param("memberId") Long memberId,
                                         @Param("statuses") Collection<BookingStatus> statuses,
                                         @Param("now") LocalDateTime now);

    @Query("""
            select count(b) from Booking b
            where b.room.id = :roomId
              and b.status in :statuses
              and b.startTime < :end
              and b.endTime > :start
            """)
    long countOverlapping(@Param("roomId") Long roomId,
                          @Param("statuses") Collection<BookingStatus> statuses,
                          @Param("start") LocalDateTime start,
                          @Param("end") LocalDateTime end);

    @Query("""
            select distinct b.room.id from Booking b
            where b.status in :statuses
              and b.startTime < :end
              and b.endTime > :start
            """)
    List<Long> findOverlappingRoomIds(@Param("statuses") Collection<BookingStatus> statuses,
                                      @Param("start") LocalDateTime start,
                                      @Param("end") LocalDateTime end);

    @Query("""
            select count(b) from Booking b
            where b.member.id = :memberId
              and b.status in :statuses
              and b.endTime > :now
            """)
    long countActiveFuture(@Param("memberId") Long memberId,
                           @Param("statuses") Collection<BookingStatus> statuses,
                           @Param("now") LocalDateTime now);

    @Query("""
            select b from Booking b
            where b.member.id = :memberId
              and b.status <> :cancelled
              and b.startTime >= :from
              and b.startTime < :to
            """)
    List<Booking> findConsumedInMonth(@Param("memberId") Long memberId,
                                      @Param("cancelled") BookingStatus cancelled,
                                      @Param("from") LocalDateTime from,
                                      @Param("to") LocalDateTime to);

    @Query("""
            select b from Booking b
            where (:memberId is null or b.member.id = :memberId)
              and (:from is null or b.startTime >= :from)
              and (:to is null or b.startTime < :to)
              and (:status is null or b.status = :status)
            order by b.startTime
            """)
    List<Booking> search(@Param("memberId") Long memberId,
                         @Param("from") LocalDateTime from,
                         @Param("to") LocalDateTime to,
                         @Param("status") BookingStatus status);
}
