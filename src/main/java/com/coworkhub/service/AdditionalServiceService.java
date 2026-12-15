package com.coworkhub.service;

import com.coworkhub.domain.AdditionalService;
import com.coworkhub.dto.ApiMapper;
import com.coworkhub.dto.CatalogDtos;
import com.coworkhub.exception.BusinessRuleException;
import com.coworkhub.exception.DuplicateResourceException;
import com.coworkhub.exception.NotFoundException;
import com.coworkhub.repository.AdditionalServiceRepository;
import com.coworkhub.repository.BookingItemRepository;
import org.springframework.data.domain.Sort;
import com.coworkhub.domain.BookingStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

import java.util.List;

@Service
public class AdditionalServiceService {

    private final AdditionalServiceRepository serviceRepository;
    private final BookingItemRepository bookingItemRepository;
    private final Clock clock;

    public AdditionalServiceService(AdditionalServiceRepository serviceRepository,
                                    BookingItemRepository bookingItemRepository,
                                    Clock clock) {
        this.serviceRepository = serviceRepository;
        this.bookingItemRepository = bookingItemRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<CatalogDtos.ServiceResponse> findAll() {
        return serviceRepository.findAll(Sort.by("name")).stream()
                .map(ApiMapper::toService)
                .toList();
    }

    @Transactional(readOnly = true)
    public CatalogDtos.ServiceResponse findById(Long id) {
        return ApiMapper.toService(getEntity(id));
    }

    @Transactional
    public CatalogDtos.ServiceResponse create(CatalogDtos.ServiceRequest request) {
        String name = request.name().trim();
        if (serviceRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Ya existe un servicio con ese nombre");
        }
        AdditionalService service = new AdditionalService();
        service.setName(name);
        service.setUnitPrice(request.unitPrice());
        return ApiMapper.toService(serviceRepository.save(service));
    }

    @Transactional
    public CatalogDtos.ServiceResponse update(Long id, CatalogDtos.ServiceRequest request) {
        AdditionalService service = getEntity(id);
        String name = request.name().trim();
        if (serviceRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new DuplicateResourceException("Ya existe un servicio con ese nombre");
        }
        service.setName(name);
        service.setUnitPrice(request.unitPrice());
        return ApiMapper.toService(serviceRepository.save(service));
    }

    @Transactional
    public void delete(Long id) {
        AdditionalService service = getEntity(id);
        if (bookingItemRepository.existsActiveFutureByServiceId(id,
                List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED),
                LocalDateTime.now(clock))) {
            throw new BusinessRuleException("RN-12",
                    "No se puede eliminar un servicio usado en reservas activas futuras");
        }
        serviceRepository.delete(service);
    }

    public AdditionalService getEntity(Long id) {
        return serviceRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Servicio adicional", id));
    }
}
