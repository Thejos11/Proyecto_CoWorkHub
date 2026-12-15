package com.coworkhub.service;

import com.coworkhub.domain.AdditionalService;
import com.coworkhub.domain.Booking;
import com.coworkhub.domain.BookingItem;
import com.coworkhub.domain.BookingStatus;
import com.coworkhub.domain.Member;
import com.coworkhub.domain.MemberStatus;
import com.coworkhub.domain.MembershipPlan;
import com.coworkhub.domain.Room;
import com.coworkhub.dto.ApiMapper;
import com.coworkhub.dto.BookingDtos;
import com.coworkhub.exception.BusinessRuleException;
import com.coworkhub.exception.ForbiddenOperationException;
import com.coworkhub.exception.NotFoundException;
import com.coworkhub.exception.ValidationException;
import com.coworkhub.repository.BookingRepository;
import com.coworkhub.repository.MemberRepository;
import com.coworkhub.repository.RoomRepository;
import com.coworkhub.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class BookingService {

    private static final List<BookingStatus> ACTIVE_STATUSES =
            List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED);

    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;
    private final MemberRepository memberRepository;
    private final AdditionalServiceService additionalServiceService;
    private final CurrentUser currentUser;
    private final BookingCostCalculator costCalculator;
    private final Clock clock;

    public BookingService(BookingRepository bookingRepository,
                          RoomRepository roomRepository,
                          MemberRepository memberRepository,
                          AdditionalServiceService additionalServiceService,
                          CurrentUser currentUser,
                          BookingCostCalculator costCalculator,
                          Clock clock) {
        this.bookingRepository = bookingRepository;
        this.roomRepository = roomRepository;
        this.memberRepository = memberRepository;
        this.additionalServiceService = additionalServiceService;
        this.currentUser = currentUser;
        this.costCalculator = costCalculator;
        this.clock = clock;
    }

    @Transactional
    public BookingDtos.Response create(BookingDtos.CreateRequest request) {
        LocalDateTime now = LocalDateTime.now(clock);
        validateTimes(request.startTime(), request.endTime(), now);

        // Bloquea la sala para que dos solicitudes simultáneas no puedan pasar RN-01 a la vez.
        Room room = roomRepository.findByIdForUpdate(request.roomId())
                .orElseThrow(() -> new NotFoundException("Sala", request.roomId()));

        if (!room.isActive()) {
            throw new ValidationException("RN-04", "La sala no está activa");
        }
        if (request.attendees() > room.getCapacity()) {
            throw new ValidationException("RN-04", "Los asistentes superan la capacidad de la sala");
        }
        validateInsideOpeningHours(room, request.startTime(), request.endTime());

        Member member = resolveMember(request.memberId());
        if (member.getStatus() != MemberStatus.ACTIVE) {
            throw new BusinessRuleException("RN-05", "Solo puede reservar un miembro ACTIVE");
        }

        long overlaps = bookingRepository.countOverlapping(
                room.getId(), ACTIVE_STATUSES, request.startTime(), request.endTime());
        if (overlaps > 0) {
            throw new BusinessRuleException("RN-01", "La sala ya está reservada en ese horario");
        }

        long activeFuture = bookingRepository.countActiveFuture(member.getId(), ACTIVE_STATUSES, now);
        MembershipPlan plan = member.getPlan();
        if (activeFuture >= plan.getMaxActiveBookings()) {
            throw new BusinessRuleException("RN-06",
                    "El miembro alcanzó el máximo de reservas activas futuras de su plan");
        }

        Booking booking = new Booking();
        booking.setRoom(room);
        booking.setMember(member);
        booking.setStartTime(request.startTime());
        booking.setEndTime(request.endTime());
        booking.setAttendees(request.attendees());
        booking.setStatus(BookingStatus.PENDING);

        BigDecimal servicesCost = addInitialServices(booking, request.services());
        booking.setServicesCost(scale(servicesCost));

        BigDecimal consumedBefore = consumedHoursInMonth(member.getId(), request.startTime());
        BigDecimal duration = costCalculator.durationHours(request.startTime(), request.endTime());
        BigDecimal roomCost = costCalculator.roomCost(
                room.getHourlyRate(),
                plan.getAverageDiscount(),
                plan.getIncludedHoursPerMonth(),
                consumedBefore,
                duration);

        booking.setRoomCost(scale(roomCost));
        booking.setTotalCost(scale(roomCost.add(servicesCost)));
        booking.setCancellationFee(scale(BigDecimal.ZERO));

        return ApiMapper.toBooking(bookingRepository.save(booking));
    }

    @Transactional(readOnly = true)
    public BookingDtos.Response findById(Long id) {
        Booking booking = getEntity(id);
        currentUser.requireSelfOrStaff(booking.getMember().getId());
        return ApiMapper.toBooking(booking);
    }

    @Transactional(readOnly = true)
    public List<BookingDtos.Response> findAll(Long memberId, LocalDate fecha, BookingStatus estado) {
        Long effectiveMemberId = memberId;
        if (!currentUser.isStaff()) {
            Long self = currentUser.memberIdOrNull();
            if (self == null) {
                throw new ForbiddenOperationException("La cuenta no está vinculada a un miembro");
            }
            if (memberId != null && !memberId.equals(self)) {
                throw new ForbiddenOperationException("Solo puede consultar sus propias reservas");
            }
            effectiveMemberId = self;
        }

        LocalDateTime from = fecha == null ? null : fecha.atStartOfDay();
        LocalDateTime to = fecha == null ? null : fecha.plusDays(1).atStartOfDay();

        return bookingRepository.search(effectiveMemberId, from, to, estado).stream()
                .map(ApiMapper::toBooking)
                .toList();
    }

    @Transactional
    public BookingDtos.Response addService(Long bookingId, BookingDtos.AddServiceRequest request) {
        Booking booking = getEntityForUpdate(bookingId);
        currentUser.requireSelfOrStaff(booking.getMember().getId());
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new BusinessRuleException("RN-10",
                    "Los servicios solo se pueden administrar mientras la reserva está PENDING");
        }

        AdditionalService service = additionalServiceService.getEntity(request.serviceId());
        BookingItem existing = booking.getItems().stream()
                .filter(item -> item.getService().getId().equals(service.getId()))
                .findFirst()
                .orElse(null);

        if (existing != null) {
            existing.setQuantity(existing.getQuantity() + request.quantity());
        } else {
            BookingItem item = new BookingItem();
            item.setService(service);
            item.setQuantity(request.quantity());
            item.setAppliedUnitPrice(service.getUnitPrice());
            booking.addItem(item);
        }
        recalculateServices(booking);
        return ApiMapper.toBooking(bookingRepository.save(booking));
    }

    @Transactional
    public BookingDtos.Response removeService(Long bookingId, Long serviceId) {
        Booking booking = getEntityForUpdate(bookingId);
        currentUser.requireSelfOrStaff(booking.getMember().getId());
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new BusinessRuleException("RN-10",
                    "Los servicios solo se pueden administrar mientras la reserva está PENDING");
        }
        BookingItem item = booking.getItems().stream()
                .filter(i -> i.getService().getId().equals(serviceId))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("La reserva no tiene el servicio " + serviceId));
        booking.removeItem(item);
        recalculateServices(booking);
        return ApiMapper.toBooking(bookingRepository.save(booking));
    }

    @Transactional
    public BookingDtos.Response confirm(Long bookingId) {
        currentUser.requireStaff();
        Booking booking = getEntityForUpdate(bookingId);
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new BusinessRuleException("RN-09", "Solo una reserva PENDING puede confirmarse");
        }
        if (booking.getStartTime().isBefore(LocalDateTime.now(clock))) {
            throw new BusinessRuleException("RN-09",
                    "No se puede confirmar una reserva cuya hora de inicio ya pasó");
        }
        booking.setStatus(BookingStatus.CONFIRMED);
        return ApiMapper.toBooking(bookingRepository.save(booking));
    }

    @Transactional
    public BookingDtos.Response cancel(Long bookingId) {
        Booking booking = getEntityForUpdate(bookingId);
        currentUser.requireSelfOrStaff(booking.getMember().getId());
        if (booking.getStatus() != BookingStatus.PENDING && booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new BusinessRuleException("RN-09", "Solo se puede cancelar una reserva PENDING o CONFIRMED");
        }

        LocalDateTime now = LocalDateTime.now(clock);
        if (booking.getStartTime().isBefore(now.plusHours(2))) {
            throw new ValidationException("RN-08",
                    "No se puede cancelar con menos de 2 h de anticipación o si la reserva ya comenzó");
        }

        BigDecimal fee = scale(BigDecimal.ZERO);
        if (booking.getStartTime().isBefore(now.plusHours(24))) {
            fee = scale(booking.getRoomCost().multiply(BigDecimal.valueOf(0.5)));
        }
        booking.setStatus(BookingStatus.CANCELLED);
        booking.setCancellationFee(fee);
        return ApiMapper.toBooking(bookingRepository.save(booking));
    }

    @Transactional
    public BookingDtos.Response complete(Long bookingId) {
        currentUser.requireStaff();
        Booking booking = getEntityForUpdate(bookingId);
        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new BusinessRuleException("RN-09", "Solo una reserva CONFIRMED puede completarse");
        }
        if (booking.getEndTime().isAfter(LocalDateTime.now(clock))) {
            throw new BusinessRuleException("RN-09",
                    "Solo puede completarse una reserva que ya terminó");
        }
        booking.setStatus(BookingStatus.COMPLETED);
        return ApiMapper.toBooking(bookingRepository.save(booking));
    }

    private Booking getEntityForUpdate(Long id) {
        return bookingRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("Reserva", id));
    }

    public Booking getEntity(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Reserva", id));
    }

    // ------------------------------------------------------------------ helpers

    private Member resolveMember(Long requestedMemberId) {
        if (currentUser.isStaff()) {
            if (requestedMemberId == null) {
                throw new IllegalArgumentException("memberId es obligatorio para ADMIN y RECEPTIONIST");
            }
            return memberRepository.findByIdForUpdate(requestedMemberId)
                    .orElseThrow(() -> new NotFoundException("Miembro", requestedMemberId));
        }

        Long selfId = currentUser.memberIdOrNull();
        if (selfId == null) {
            throw new ForbiddenOperationException("La cuenta no está vinculada a un miembro");
        }
        if (requestedMemberId != null && !requestedMemberId.equals(selfId)) {
            throw new ForbiddenOperationException("Solo puede reservar a su propio nombre");
        }
        return memberRepository.findByIdForUpdate(selfId)
                .orElseThrow(() -> new NotFoundException("Miembro", selfId));
    }

    private void validateTimes(LocalDateTime start, LocalDateTime end, LocalDateTime now) {
        if (start.getSecond() != 0 || start.getNano() != 0
                || end.getSecond() != 0 || end.getNano() != 0) {
            throw new ValidationException("RN-02",
                    "Las horas de inicio y fin deben expresarse en minutos exactos, sin segundos");
        }
        if (!end.isAfter(start)) {
            throw new ValidationException("RN-02", "La hora de fin debe ser posterior a la de inicio");
        }
        if (!start.toLocalDate().equals(end.toLocalDate())) {
            throw new ValidationException("RN-02", "La reserva debe empezar y terminar el mismo día");
        }
        long minutes = Duration.between(start, end).toMinutes();
        if (minutes < 30 || minutes > 480 || minutes % 30 != 0) {
            throw new ValidationException("RN-02",
                    "La reserva debe durar entre 30 min y 8 h, en múltiplos de 30 min");
        }
        if (start.isBefore(now.plusHours(1))) {
            throw new ValidationException("RN-03",
                    "La reserva debe ser futura y con al menos 1 h de anticipación");
        }
    }

    private void validateInsideOpeningHours(Room room, LocalDateTime start, LocalDateTime end) {
        if (start.toLocalTime().isBefore(room.getLocation().getOpeningTime())
                || end.toLocalTime().isAfter(room.getLocation().getClosingTime())) {
            throw new ValidationException("RN-03", "La reserva está fuera del horario de la sede");
        }
    }

    private BigDecimal addInitialServices(Booking booking, List<BookingDtos.ServiceItemRequest> services) {
        if (services == null || services.isEmpty()) {
            return BigDecimal.ZERO;
        }
        Map<Long, Integer> quantities = new LinkedHashMap<>();
        for (BookingDtos.ServiceItemRequest item : services) {
            quantities.merge(item.serviceId(), item.quantity(), Integer::sum);
        }

        BigDecimal total = BigDecimal.ZERO;
        for (Map.Entry<Long, Integer> entry : quantities.entrySet()) {
            AdditionalService service = additionalServiceService.getEntity(entry.getKey());
            BookingItem item = new BookingItem();
            item.setService(service);
            item.setQuantity(entry.getValue());
            item.setAppliedUnitPrice(service.getUnitPrice());
            booking.addItem(item);
            total = total.add(item.getSubtotal());
        }
        return total;
    }

    private void recalculateServices(Booking booking) {
        BigDecimal servicesCost = booking.getItems().stream()
                .map(BookingItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        booking.setServicesCost(scale(servicesCost));
        booking.setTotalCost(scale(booking.getRoomCost().add(servicesCost)));
    }

    private BigDecimal consumedHoursInMonth(Long memberId, LocalDateTime reference) {
        LocalDateTime from = reference.withDayOfMonth(1).toLocalDate().atStartOfDay();
        LocalDateTime to = from.plusMonths(1);
        List<Booking> bookings = bookingRepository.findConsumedInMonth(
                memberId, BookingStatus.CANCELLED, from, to);
        return bookings.stream()
                .filter(booking -> booking.getStartTime().isBefore(reference))
                .map(booking -> costCalculator.durationHours(booking.getStartTime(), booking.getEndTime()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal scale(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}
