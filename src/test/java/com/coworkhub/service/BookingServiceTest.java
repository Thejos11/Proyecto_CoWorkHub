package com.coworkhub.service;

import com.coworkhub.domain.Booking;
import com.coworkhub.domain.BookingStatus;
import com.coworkhub.domain.Location;
import com.coworkhub.domain.Member;
import com.coworkhub.domain.MemberStatus;
import com.coworkhub.domain.MembershipPlan;
import com.coworkhub.domain.Room;
import com.coworkhub.domain.RoomType;
import com.coworkhub.dto.BookingDtos;
import com.coworkhub.exception.BusinessRuleException;
import com.coworkhub.exception.ForbiddenOperationException;
import com.coworkhub.exception.ValidationException;
import com.coworkhub.repository.BookingRepository;
import com.coworkhub.repository.MemberRepository;
import com.coworkhub.repository.RoomRepository;
import com.coworkhub.security.CurrentUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BookingServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 6, 1, 8, 0);

    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private RoomRepository roomRepository;
    @Mock
    private MemberRepository memberRepository;
    @Mock
    private AdditionalServiceService additionalServiceService;
    @Mock
    private CurrentUser currentUser;

    private BookingService service;
    private Room room;
    private Member member;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-06-01T08:00:00Z"), ZoneOffset.UTC);
        service = new BookingService(bookingRepository, roomRepository, memberRepository,
                additionalServiceService, currentUser, new BookingCostCalculator(), clock);

        Location location = new Location();
        location.setName("Sede Centro");
        location.setOpeningTime(LocalTime.of(7, 0));
        location.setClosingTime(LocalTime.of(20, 0));

        room = new Room();
        room.setId(1L);
        room.setName("Sala Roble");
        room.setType(RoomType.MEETING_ROOM);
        room.setCapacity(10);
        room.setHourlyRate(new BigDecimal("100000.00"));
        room.setActive(true);
        room.setLocation(location);

        MembershipPlan plan = new MembershipPlan();
        plan.setId(2L);
        plan.setName("Profesional");
        plan.setIncludedHoursPerMonth(10);
        plan.setAverageDiscount(new BigDecimal("10.00"));
        plan.setMaxActiveBookings(3);

        member = new Member();
        member.setId(2L);
        member.setFullName("Ana Gómez");
        member.setDocumentNumber("10203040");
        member.setEmail("ana@coworkhub.com");
        member.setStatus(MemberStatus.ACTIVE);
        member.setPlan(plan);

        when(currentUser.isStaff()).thenReturn(true);
    }

    @Test
    void createsBookingWithZeroRoomCostWhenPlanStillHasHours() {
        mockHappyPath();

        BookingDtos.Response response = service.create(request(NOW.plusDays(1).withHour(10), 2, 3));

        assertEquals(BookingStatus.PENDING, response.status());
        assertEquals(new BigDecimal("0.00"), response.roomCost());
        assertEquals(new BigDecimal("0.00"), response.totalCost());
    }

    @Test
    void chargesOnlyExcessHoursAtCheckout() {
        member.getPlan().setIncludedHoursPerMonth(1);
        mockHappyPath();

        BookingDtos.Response response = service.create(request(NOW.plusDays(1).withHour(10), 2, 3));

        // 1 hora excedente * 100000 * 0.90
        assertEquals(new BigDecimal("90000.00"), response.roomCost());
    }

    @Test
    void rejectsOverlappingBookingWithRn01() {
        mockHappyPath();
        when(bookingRepository.countOverlapping(eq(1L), anyCollection(), any(), any())).thenReturn(1L);

        BusinessRuleException error = assertThrows(BusinessRuleException.class,
                () -> service.create(request(NOW.plusDays(1).withHour(10), 2, 3)));

        assertEquals("RN-01", error.getCodigo());
    }

    @Test
    void rejectsInactiveRoomWithRn04() {
        room.setActive(false);
        mockHappyPath();

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.create(request(NOW.plusDays(1).withHour(10), 2, 1)));

        assertEquals("RN-04", error.getCodigo());
    }

    @Test
    void rejectsAttendeesOverCapacityWithRn04() {
        mockHappyPath();

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.create(request(NOW.plusDays(1).withHour(10), 2, 11)));

        assertEquals("RN-04", error.getCodigo());
    }

    @Test
    void rejectsSuspendedMemberWithRn05() {
        member.setStatus(MemberStatus.SUSPENDED);
        mockHappyPath();

        BusinessRuleException error = assertThrows(BusinessRuleException.class,
                () -> service.create(request(NOW.plusDays(1).withHour(10), 2, 1)));

        assertEquals("RN-05", error.getCodigo());
    }

    @Test
    void rejectsTooManyActiveBookingsWithRn06() {
        mockHappyPath();
        when(bookingRepository.countActiveFuture(eq(2L), anyCollection(), any())).thenReturn(3L);

        BusinessRuleException error = assertThrows(BusinessRuleException.class,
                () -> service.create(request(NOW.plusDays(1).withHour(10), 2, 1)));

        assertEquals("RN-06", error.getCodigo());
    }

    @Test
    void rejectsDurationThatIsNotAMultipleOfThirtyMinutesWithRn02() {
        ValidationException error = assertThrows(ValidationException.class,
                () -> service.create(request(NOW.plusDays(1).withHour(10), 0, 1, 45)));

        assertEquals("RN-02", error.getCodigo());
    }

    @Test
    void rejectsBookingOutsideLocationOpeningHoursWithRn03() {
        mockHappyPath();

        ValidationException error = assertThrows(ValidationException.class,
                () -> service.create(request(NOW.plusDays(1).withHour(6), 2, 1)));

        assertEquals("RN-03", error.getCodigo());
    }

    @Test
    void rejectsBookingWithLessThanOneHourNoticeWithRn03() {
        ValidationException error = assertThrows(ValidationException.class,
                () -> service.create(request(NOW.plusMinutes(30), 1, 1)));

        assertEquals("RN-03", error.getCodigo());
    }

    @Test
    void cancelWithMoreThan24HoursHasNoFee() {
        Booking booking = confirmedBooking(NOW.plusHours(36));
        when(bookingRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

        BookingDtos.Response response = service.cancel(10L);

        assertEquals(BookingStatus.CANCELLED, response.status());
        assertEquals(new BigDecimal("0.00"), response.cancellationFee());
    }

    @Test
    void cancelBetween24And2HoursChargesHalfOfRoomCost() {
        Booking booking = confirmedBooking(NOW.plusHours(5));
        when(bookingRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

        BookingDtos.Response response = service.cancel(10L);

        assertEquals(new BigDecimal("50000.00"), response.cancellationFee());
    }

    @Test
    void cancelWithLessThan2HoursIsRejectedWithRn08() {
        Booking booking = confirmedBooking(NOW.plusHours(1));
        when(bookingRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(booking));

        ValidationException error = assertThrows(ValidationException.class, () -> service.cancel(10L));

        assertEquals("RN-08", error.getCodigo());
    }

    @Test
    void confirmingACancelledBookingIsRejectedWithRn09() {
        Booking booking = confirmedBooking(NOW.plusDays(2));
        booking.setStatus(BookingStatus.CANCELLED);
        when(bookingRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(booking));

        BusinessRuleException error = assertThrows(BusinessRuleException.class, () -> service.confirm(10L));

        assertEquals("RN-09", error.getCodigo());
    }

    @Test
    void memberCannotCancelAnotherMembersBooking() {
        // RN-13 con el CurrentUser REAL (no mockeado): ana es miembro 1 y la reserva es del miembro 2.
        com.coworkhub.repository.UserAccountRepository accounts =
                org.mockito.Mockito.mock(com.coworkhub.repository.UserAccountRepository.class);
        Member ana = new Member();
        ana.setId(1L);
        com.coworkhub.domain.UserAccount account = new com.coworkhub.domain.UserAccount();
        account.setUsername("ana");
        account.setMember(ana);
        when(accounts.findByUsername("ana")).thenReturn(Optional.of(account));

        var realCurrentUser = new CurrentUser(accounts);
        Clock clock = Clock.fixed(Instant.parse("2026-06-01T08:00:00Z"), ZoneOffset.UTC);
        BookingService realService = new BookingService(bookingRepository, roomRepository,
                memberRepository, additionalServiceService, realCurrentUser,
                new BookingCostCalculator(), clock);

        Booking booking = confirmedBooking(NOW.plusDays(2));
        when(bookingRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(booking));

        var auth = new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                "ana", null, java.util.List.of(
                        new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_MEMBER")));
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(auth);
        try {
            assertThrows(ForbiddenOperationException.class, () -> realService.cancel(10L));
        } finally {
            org.springframework.security.core.context.SecurityContextHolder.clearContext();
        }
    }

    @Test
    void cancelExactlyAtTwoHoursNoticeIsAllowedWithHalfFee() {
        Booking booking = confirmedBooking(NOW.plusHours(2));
        when(bookingRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

        BookingDtos.Response response = service.cancel(10L);

        assertEquals(BookingStatus.CANCELLED, response.status());
        assertEquals(new BigDecimal("50000.00"), response.cancellationFee());
    }

    @Test
    void completingAFutureBookingIsRejectedWithRn09() {
        Booking booking = confirmedBooking(NOW.plusDays(1));
        when(bookingRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(booking));

        BusinessRuleException error = assertThrows(BusinessRuleException.class, () -> service.complete(10L));

        assertEquals("RN-09", error.getCodigo());
    }

    @Test
    void completingAPastBookingIsAllowed() {
        Booking booking = confirmedBooking(NOW.minusHours(3));
        when(bookingRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

        BookingDtos.Response response = service.complete(10L);

        assertEquals(BookingStatus.COMPLETED, response.status());
    }

    @Test
    void confirmingAPastPendingBookingIsRejectedWithRn09() {
        Booking booking = confirmedBooking(NOW.minusHours(1));
        booking.setStatus(BookingStatus.PENDING);
        when(bookingRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(booking));

        BusinessRuleException error = assertThrows(BusinessRuleException.class, () -> service.confirm(10L));

        assertEquals("RN-09", error.getCodigo());
    }

    @Test
    void rejectsTimesWithSecondsWithRn02() {
        LocalDateTime start = NOW.plusDays(1).withHour(10).withSecond(30);
        ValidationException error = assertThrows(ValidationException.class,
                () -> service.create(request(start, 2, 1)));

        assertEquals("RN-02", error.getCodigo());
    }

    private void mockHappyPath() {
        when(roomRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(room));
        when(memberRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(member));
        when(bookingRepository.countOverlapping(eq(1L), anyCollection(), any(), any())).thenReturn(0L);
        when(bookingRepository.countActiveFuture(eq(2L), anyCollection(), any())).thenReturn(0L);
        when(bookingRepository.findConsumedInMonth(eq(2L), any(), any(), any())).thenReturn(List.of());
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private BookingDtos.CreateRequest request(LocalDateTime start, int durationHours, int attendees) {
        return request(start, durationHours, attendees, 0);
    }

    private BookingDtos.CreateRequest request(LocalDateTime start, int durationHours, int attendees, int extraMinutes) {
        LocalDateTime end = start.plusHours(durationHours).plusMinutes(extraMinutes);
        return new BookingDtos.CreateRequest(2L, 1L, start, end, attendees, null);
    }

    private Booking confirmedBooking(LocalDateTime start) {
        Booking booking = new Booking();
        booking.setId(10L);
        booking.setRoom(room);
        booking.setMember(member);
        booking.setStartTime(start);
        booking.setEndTime(start.plusHours(2));
        booking.setAttendees(2);
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setRoomCost(new BigDecimal("100000.00"));
        booking.setServicesCost(BigDecimal.ZERO);
        booking.setTotalCost(new BigDecimal("100000.00"));
        booking.setCancellationFee(BigDecimal.ZERO);
        booking.setItems(new ArrayList<>());
        return booking;
    }
}
