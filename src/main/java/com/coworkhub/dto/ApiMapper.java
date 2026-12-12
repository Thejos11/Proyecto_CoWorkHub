package com.coworkhub.dto;

import com.coworkhub.domain.AdditionalService;
import com.coworkhub.domain.Booking;
import com.coworkhub.domain.BookingItem;
import com.coworkhub.domain.Equipment;
import com.coworkhub.domain.Location;
import com.coworkhub.domain.Member;
import com.coworkhub.domain.MembershipPlan;
import com.coworkhub.domain.Room;

import java.util.Comparator;
import java.util.List;

public final class ApiMapper {

    private ApiMapper() {
    }

    public static CatalogDtos.LocationResponse toLocation(Location location) {
        return new CatalogDtos.LocationResponse(
                location.getId(),
                location.getName(),
                location.getCity(),
                location.getAddress(),
                location.getOpeningTime(),
                location.getClosingTime());
    }

    public static CatalogDtos.EquipmentResponse toEquipment(Equipment equipment) {
        return new CatalogDtos.EquipmentResponse(equipment.getId(), equipment.getName());
    }

    public static CatalogDtos.RoomResponse toRoom(Room room) {
        List<CatalogDtos.EquipmentResponse> equipments = room.getEquipments().stream()
                .sorted(Comparator.comparing(Equipment::getName))
                .map(ApiMapper::toEquipment)
                .toList();
        return new CatalogDtos.RoomResponse(
                room.getId(),
                room.getName(),
                room.getType(),
                room.getCapacity(),
                room.getHourlyRate(),
                room.isActive(),
                room.getLocation().getId(),
                room.getLocation().getName(),
                equipments);
    }

    public static CatalogDtos.PlanResponse toPlan(MembershipPlan plan) {
        return new CatalogDtos.PlanResponse(
                plan.getId(),
                plan.getName(),
                plan.getIncludedHoursPerMonth(),
                plan.getAverageDiscount(),
                plan.getMaxActiveBookings());
    }

    public static CatalogDtos.ServiceResponse toService(AdditionalService service) {
        return new CatalogDtos.ServiceResponse(service.getId(), service.getName(), service.getUnitPrice());
    }

    public static MemberDtos.Response toMember(Member member) {
        String username = member.getUserAccount() == null ? null : member.getUserAccount().getUsername();
        return new MemberDtos.Response(
                member.getId(),
                member.getDocumentNumber(),
                member.getFullName(),
                member.getEmail(),
                member.getStatus(),
                member.getPlan().getId(),
                member.getPlan().getName(),
                username);
    }

    public static BookingDtos.ItemResponse toItem(BookingItem item) {
        return new BookingDtos.ItemResponse(
                item.getService().getId(),
                item.getService().getName(),
                item.getQuantity(),
                item.getAppliedUnitPrice(),
                item.getSubtotal());
    }

    public static BookingDtos.Response toBooking(Booking booking) {
        List<BookingDtos.ItemResponse> items = booking.getItems().stream()
                .map(ApiMapper::toItem)
                .toList();
        return new BookingDtos.Response(
                booking.getId(),
                booking.getMember().getId(),
                booking.getMember().getFullName(),
                booking.getRoom().getId(),
                booking.getRoom().getName(),
                booking.getRoom().getLocation().getName(),
                booking.getStartTime(),
                booking.getEndTime(),
                booking.getAttendees(),
                booking.getStatus(),
                booking.getRoomCost(),
                booking.getServicesCost(),
                booking.getTotalCost(),
                booking.getCancellationFee(),
                items);
    }

    public static AvailabilityDtos.Response toAvailability(Room room) {
        return new AvailabilityDtos.Response(
                room.getId(),
                room.getName(),
                room.getType(),
                room.getCapacity(),
                room.getHourlyRate(),
                room.getLocation().getId(),
                room.getLocation().getName(),
                room.getLocation().getOpeningTime(),
                room.getLocation().getClosingTime(),
                room.getEquipments().stream()
                        .sorted(Comparator.comparing(Equipment::getName))
                        .map(Equipment::getName)
                        .toList());
    }
}
