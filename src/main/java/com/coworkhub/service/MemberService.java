package com.coworkhub.service;

import com.coworkhub.domain.Booking;
import com.coworkhub.domain.BookingStatus;
import com.coworkhub.domain.Member;
import com.coworkhub.domain.MemberStatus;
import com.coworkhub.domain.MembershipPlan;
import com.coworkhub.domain.Role;
import com.coworkhub.domain.UserAccount;
import com.coworkhub.dto.ApiMapper;
import com.coworkhub.dto.MemberDtos;
import com.coworkhub.exception.BusinessRuleException;
import com.coworkhub.exception.DuplicateResourceException;
import com.coworkhub.exception.NotFoundException;
import com.coworkhub.repository.BookingRepository;
import com.coworkhub.repository.MemberRepository;
import com.coworkhub.repository.UserAccountRepository;
import com.coworkhub.security.CurrentUser;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.List;

@Service
public class MemberService {

    private final MemberRepository memberRepository;
    private final UserAccountRepository userAccountRepository;
    private final BookingRepository bookingRepository;
    private final PlanService planService;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUser currentUser;
    private final BookingCostCalculator costCalculator;
    private final Clock clock;

    public MemberService(MemberRepository memberRepository,
                         UserAccountRepository userAccountRepository,
                         BookingRepository bookingRepository,
                         PlanService planService,
                         PasswordEncoder passwordEncoder,
                         CurrentUser currentUser,
                         BookingCostCalculator costCalculator,
                         Clock clock) {
        this.memberRepository = memberRepository;
        this.userAccountRepository = userAccountRepository;
        this.bookingRepository = bookingRepository;
        this.planService = planService;
        this.passwordEncoder = passwordEncoder;
        this.currentUser = currentUser;
        this.costCalculator = costCalculator;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<MemberDtos.Response> findAll(String name, MemberStatus status) {
        currentUser.requireStaff();
        String normalizedName = (name == null || name.isBlank()) ? null : name.trim();
        return memberRepository.search(normalizedName, status).stream()
                .map(ApiMapper::toMember)
                .toList();
    }

    @Transactional(readOnly = true)
    public MemberDtos.Response findById(Long id) {
        Member member = getEntity(id);
        currentUser.requireSelfOrStaff(member.getId());
        return ApiMapper.toMember(member);
    }

    @Transactional
    public MemberDtos.Response create(MemberDtos.CreateRequest request) {
        currentUser.requireStaff();
        String document = request.documentNumber().trim();
        String email = request.email().trim();
        String username = request.username().trim();

        if (memberRepository.existsByDocumentNumber(document)) {
            throw new DuplicateResourceException("Ya existe un miembro con ese documento");
        }
        if (memberRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Ya existe un miembro con ese email");
        }
        if (userAccountRepository.existsByUsernameIgnoreCase(username)) {
            throw new DuplicateResourceException("Ya existe una cuenta con ese usuario");
        }

        MembershipPlan plan = planService.getEntity(request.planId());

        Member member = new Member();
        member.setDocumentNumber(document);
        member.setFullName(request.fullName().trim());
        member.setEmail(email);
        member.setStatus(MemberStatus.ACTIVE);
        member.setPlan(plan);
        memberRepository.save(member);

        UserAccount account = new UserAccount();
        account.setUsername(username);
        account.setPassword(passwordEncoder.encode(request.password()));
        account.setRole(Role.MEMBER);
        account.setMember(member);
        userAccountRepository.save(account);
        member.setUserAccount(account);

        return ApiMapper.toMember(member);
    }

    @Transactional
    public MemberDtos.Response update(Long id, MemberDtos.UpdateRequest request) {
        currentUser.requireStaff();
        Member member = getEntity(id);
        String email = request.email().trim();
        if (memberRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new DuplicateResourceException("Ya existe un miembro con ese email");
        }
        MembershipPlan plan = planService.getEntity(request.planId());
        member.setFullName(request.fullName().trim());
        member.setEmail(email);
        member.setPlan(plan);
        return ApiMapper.toMember(memberRepository.save(member));
    }

    @Transactional
    public MemberDtos.Response suspend(Long id) {
        currentUser.requireStaff();
        Member member = getEntity(id);
        member.setStatus(MemberStatus.SUSPENDED);
        return ApiMapper.toMember(memberRepository.save(member));
    }

    @Transactional
    public MemberDtos.Response activate(Long id) {
        currentUser.requireStaff();
        Member member = getEntity(id);
        member.setStatus(MemberStatus.ACTIVE);
        return ApiMapper.toMember(memberRepository.save(member));
    }

    @Transactional
    public void delete(Long id) {
        currentUser.requireStaff();
        Member member = getEntity(id);
        if (bookingRepository.existsActiveFutureByMemberId(id,
                java.util.List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED),
                LocalDateTime.now(clock))) {
            throw new BusinessRuleException("RN-12",
                    "No se puede eliminar un miembro con reservas activas futuras");
        }
        UserAccount account = member.getUserAccount();
        if (account != null) {
            userAccountRepository.delete(account);
        }
        memberRepository.delete(member);
    }

    @Transactional(readOnly = true)
    public MemberDtos.ConsumptionResponse consumption(Long id, String month) {
        Member member = getEntity(id);
        currentUser.requireSelfOrStaff(member.getId());

        YearMonth yearMonth = parseMonth(month);
        LocalDateTime from = yearMonth.atDay(1).atStartOfDay();
        LocalDateTime to = yearMonth.plusMonths(1).atDay(1).atStartOfDay();

        List<Booking> bookings = bookingRepository
                .findConsumedInMonth(member.getId(), BookingStatus.CANCELLED, from, to)
                .stream()
                .sorted(Comparator.comparing(Booking::getStartTime))
                .toList();

        MembershipPlan plan = member.getPlan();
        BigDecimal used = BigDecimal.ZERO;
        // Costo de sala ya calculado y congelado al crear cada reserva (RN-07):
        // no recalcular con el plan/tarifa actuales, que pueden haber cambiado.
        BigDecimal excessCost = BigDecimal.ZERO;

        for (Booking booking : bookings) {
            BigDecimal hours = costCalculator.durationHours(booking.getStartTime(), booking.getEndTime());
            used = used.add(hours);
            excessCost = excessCost.add(
                    booking.getRoomCost() == null ? BigDecimal.ZERO : booking.getRoomCost());
        }

        BigDecimal included = BigDecimal.valueOf(plan.getIncludedHoursPerMonth());
        BigDecimal remaining = included.subtract(used).max(BigDecimal.ZERO);
        BigDecimal excess = used.subtract(included).max(BigDecimal.ZERO);

        return new MemberDtos.ConsumptionResponse(
                member.getId(),
                member.getFullName(),
                yearMonth.toString(),
                scale(included),
                scale(used),
                scale(remaining),
                scale(excess),
                scale(excessCost));
    }

    public Member getEntity(Long id) {
        return memberRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Miembro", id));
    }

    private YearMonth parseMonth(String month) {
        try {
            return YearMonth.parse(month);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("El parámetro month debe tener el formato yyyy-MM");
        }
    }

    private BigDecimal scale(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}
