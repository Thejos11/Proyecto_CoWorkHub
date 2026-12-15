package com.coworkhub.service;

import com.coworkhub.domain.Equipment;
import com.coworkhub.domain.Location;
import com.coworkhub.domain.Room;
import com.coworkhub.dto.ApiMapper;
import com.coworkhub.dto.CatalogDtos;
import com.coworkhub.exception.BusinessRuleException;
import com.coworkhub.exception.DuplicateResourceException;
import com.coworkhub.exception.NotFoundException;
import com.coworkhub.repository.BookingRepository;
import com.coworkhub.repository.EquipmentRepository;
import com.coworkhub.repository.RoomRepository;
import org.springframework.data.domain.Sort;
import com.coworkhub.domain.BookingStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class RoomService {

    private final RoomRepository roomRepository;
    private final EquipmentRepository equipmentRepository;
    private final BookingRepository bookingRepository;
    private final LocationService locationService;
    private final Clock clock;

    public RoomService(RoomRepository roomRepository,
                       EquipmentRepository equipmentRepository,
                       BookingRepository bookingRepository,
                       LocationService locationService,
                       Clock clock) {
        this.roomRepository = roomRepository;
        this.equipmentRepository = equipmentRepository;
        this.bookingRepository = bookingRepository;
        this.locationService = locationService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<CatalogDtos.RoomResponse> findAll() {
        return roomRepository.findAll(Sort.by("name")).stream()
                .map(ApiMapper::toRoom)
                .toList();
    }

    @Transactional(readOnly = true)
    public CatalogDtos.RoomResponse findById(Long id) {
        return ApiMapper.toRoom(getEntity(id));
    }

    @Transactional
    public CatalogDtos.RoomResponse create(CatalogDtos.RoomRequest request) {
        Location location = locationService.getEntity(request.locationId());
        String name = request.name().trim();
        if (roomRepository.existsByLocationIdAndName(location.getId(), name)) {
            throw new DuplicateResourceException("Ya existe una sala con ese nombre en la sede");
        }
        Room room = new Room();
        room.setLocation(location);
        apply(room, request, name);
        return ApiMapper.toRoom(roomRepository.save(room));
    }

    @Transactional
    public CatalogDtos.RoomResponse update(Long id, CatalogDtos.RoomRequest request) {
        Room room = getEntity(id);
        Location location = locationService.getEntity(request.locationId());
        String name = request.name().trim();
        if (roomRepository.existsByLocationIdAndNameAndIdNot(location.getId(), name, id)) {
            throw new DuplicateResourceException("Ya existe una sala con ese nombre en la sede");
        }
        room.setLocation(location);
        apply(room, request, name);
        return ApiMapper.toRoom(roomRepository.save(room));
    }

    @Transactional
    public void delete(Long id) {
        Room room = getEntity(id);
        if (bookingRepository.existsActiveFutureByRoomId(id,
                List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED),
                LocalDateTime.now(clock))) {
            throw new BusinessRuleException("RN-12",
                    "No se puede eliminar una sala con reservas activas futuras");
        }
        roomRepository.delete(room);
    }

    public Room getEntity(Long id) {
        return roomRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Sala", id));
    }

    private void apply(Room room, CatalogDtos.RoomRequest request, String name) {
        room.setName(name);
        room.setType(request.type());
        room.setCapacity(request.capacity());
        room.setHourlyRate(request.hourlyRate());
        room.setActive(request.active());
        room.setEquipments(loadEquipments(request.equipmentIds()));
    }

    private Set<Equipment> loadEquipments(Set<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new LinkedHashSet<>();
        }
        List<Equipment> equipments = equipmentRepository.findAllById(ids);
        if (equipments.size() != ids.size()) {
            throw new NotFoundException("Uno o más equipamientos no existen");
        }
        return new LinkedHashSet<>(equipments);
    }
}
