package com.coworkhub.service;

import com.coworkhub.domain.Location;
import com.coworkhub.dto.ApiMapper;
import com.coworkhub.dto.CatalogDtos;
import com.coworkhub.exception.BusinessRuleException;
import com.coworkhub.exception.DuplicateResourceException;
import com.coworkhub.exception.NotFoundException;
import com.coworkhub.repository.LocationRepository;
import com.coworkhub.repository.RoomRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class LocationService {

    private final LocationRepository locationRepository;
    private final RoomRepository roomRepository;

    public LocationService(LocationRepository locationRepository, RoomRepository roomRepository) {
        this.locationRepository = locationRepository;
        this.roomRepository = roomRepository;
    }

    @Transactional(readOnly = true)
    public List<CatalogDtos.LocationResponse> findAll() {
        return locationRepository.findAll(Sort.by("name")).stream()
                .map(ApiMapper::toLocation)
                .toList();
    }

    @Transactional(readOnly = true)
    public CatalogDtos.LocationResponse findById(Long id) {
        return ApiMapper.toLocation(getEntity(id));
    }

    @Transactional
    public CatalogDtos.LocationResponse create(CatalogDtos.LocationRequest request) {
        validateHours(request);
        if (locationRepository.existsByNameIgnoreCase(request.name().trim())) {
            throw new DuplicateResourceException("Ya existe una sede con ese nombre");
        }
        Location location = new Location();
        apply(location, request);
        return ApiMapper.toLocation(locationRepository.save(location));
    }

    @Transactional
    public CatalogDtos.LocationResponse update(Long id, CatalogDtos.LocationRequest request) {
        validateHours(request);
        if (locationRepository.existsByNameIgnoreCaseAndIdNot(request.name().trim(), id)) {
            throw new DuplicateResourceException("Ya existe una sede con ese nombre");
        }
        Location location = getEntity(id);
        apply(location, request);
        return ApiMapper.toLocation(locationRepository.save(location));
    }

    @Transactional
    public void delete(Long id) {
        Location location = getEntity(id);
        if (roomRepository.countByLocationId(id) > 0) {
            throw new BusinessRuleException("RN-12", "No se puede eliminar una sede que tiene salas");
        }
        locationRepository.delete(location);
    }

    public Location getEntity(Long id) {
        return locationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Sede", id));
    }

    private void validateHours(CatalogDtos.LocationRequest request) {
        if (!request.openingTime().isBefore(request.closingTime())) {
            throw new IllegalArgumentException("La hora de apertura debe ser anterior a la de cierre");
        }
    }

    private void apply(Location location, CatalogDtos.LocationRequest request) {
        location.setName(request.name().trim());
        location.setCity(request.city().trim());
        location.setAddress(request.address().trim());
        location.setOpeningTime(request.openingTime());
        location.setClosingTime(request.closingTime());
    }
}
