package com.coworkhub.service;

import com.coworkhub.domain.MembershipPlan;
import com.coworkhub.dto.ApiMapper;
import com.coworkhub.dto.CatalogDtos;
import com.coworkhub.exception.BusinessRuleException;
import com.coworkhub.exception.DuplicateResourceException;
import com.coworkhub.exception.NotFoundException;
import com.coworkhub.repository.MemberRepository;
import com.coworkhub.repository.MembershipPlanRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PlanService {

    private final MembershipPlanRepository planRepository;
    private final MemberRepository memberRepository;

    public PlanService(MembershipPlanRepository planRepository, MemberRepository memberRepository) {
        this.planRepository = planRepository;
        this.memberRepository = memberRepository;
    }

    @Transactional(readOnly = true)
    public List<CatalogDtos.PlanResponse> findAll() {
        return planRepository.findAll(Sort.by("name")).stream()
                .map(ApiMapper::toPlan)
                .toList();
    }

    @Transactional(readOnly = true)
    public CatalogDtos.PlanResponse findById(Long id) {
        return ApiMapper.toPlan(getEntity(id));
    }

    @Transactional
    public CatalogDtos.PlanResponse create(CatalogDtos.PlanRequest request) {
        String name = request.name().trim();
        if (planRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Ya existe un plan con ese nombre");
        }
        MembershipPlan plan = new MembershipPlan();
        apply(plan, request);
        return ApiMapper.toPlan(planRepository.save(plan));
    }

    @Transactional
    public CatalogDtos.PlanResponse update(Long id, CatalogDtos.PlanRequest request) {
        MembershipPlan plan = getEntity(id);
        String name = request.name().trim();
        if (planRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new DuplicateResourceException("Ya existe un plan con ese nombre");
        }
        apply(plan, request);
        return ApiMapper.toPlan(planRepository.save(plan));
    }

    @Transactional
    public void delete(Long id) {
        MembershipPlan plan = getEntity(id);
        if (memberRepository.countByPlanId(id) > 0) {
            throw new BusinessRuleException("RN-12", "No se puede eliminar un plan con miembros asociados");
        }
        planRepository.delete(plan);
    }

    public MembershipPlan getEntity(Long id) {
        return planRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Plan", id));
    }

    private void apply(MembershipPlan plan, CatalogDtos.PlanRequest request) {
        plan.setName(request.name().trim());
        plan.setIncludedHoursPerMonth(request.includedHoursPerMonth());
        plan.setAverageDiscount(request.averageDiscount());
        plan.setMaxActiveBookings(request.maxActiveBookings());
    }
}
