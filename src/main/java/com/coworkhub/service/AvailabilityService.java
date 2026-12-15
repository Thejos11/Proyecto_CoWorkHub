package com.coworkhub.service;

import com.coworkhub.domain.BookingStatus;
import com.coworkhub.domain.Room;
import com.coworkhub.dto.ApiMapper;
import com.coworkhub.dto.AvailabilityDtos;
import com.coworkhub.repository.BookingRepository;
import com.coworkhub.repository.RoomRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
public class AvailabilityService {

    private static final List<BookingStatus> ACTIVE_STATUSES =
            List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED);

    private final RoomRepository roomRepository;
    private final BookingRepository bookingRepository;

    public AvailabilityService(RoomRepository roomRepository, BookingRepository bookingRepository) {
        this.roomRepository = roomRepository;
        this.bookingRepository = bookingRepository;
    }

    @Transactional(readOnly = true)
    public List<AvailabilityDtos.Response> findAvailableRooms(Long roomId,
                                                              LocalDate fecha,
                                                              LocalTime horaInicio,
                                                              LocalTime horaFin,
                                                              Integer capacidadMinima,
                                                              List<Long> equipamientoIds) {
        if (fecha == null || horaInicio == null || horaFin == null) {
            throw new IllegalArgumentException("fecha, horaInicio y horaFin son obligatorios");
        }
        if (!horaInicio.isBefore(horaFin)) {
            throw new IllegalArgumentException("horaInicio debe ser anterior a horaFin");
        }

        LocalDateTime start = LocalDateTime.of(fecha, horaInicio);
        LocalDateTime end = LocalDateTime.of(fecha, horaFin);

        java.util.Set<Long> busyRoomIds = new java.util.HashSet<>(
                bookingRepository.findOverlappingRoomIds(ACTIVE_STATUSES, start, end));

        return roomRepository.findByActiveTrueOrderByNameAsc().stream()
                .filter(room -> roomId == null || room.getId().equals(roomId))
                .filter(room -> capacidadMinima == null || room.getCapacity() >= capacidadMinima)
                .filter(room -> hasAllEquipments(room, equipamientoIds))
                .filter(room -> isInsideOpeningHours(room, horaInicio, horaFin))
                .filter(room -> !busyRoomIds.contains(room.getId()))
                .map(ApiMapper::toAvailability)
                .toList();
    }

    private boolean hasAllEquipments(Room room, List<Long> equipmentIds) {
        if (equipmentIds == null || equipmentIds.isEmpty()) {
            return true;
        }
        return room.getEquipments().stream()
                .map(equipment -> equipment.getId())
                .toList()
                .containsAll(equipmentIds);
    }

    private boolean isInsideOpeningHours(Room room, LocalTime start, LocalTime end) {
        return !start.isBefore(room.getLocation().getOpeningTime())
                && !end.isAfter(room.getLocation().getClosingTime());
    }
}
