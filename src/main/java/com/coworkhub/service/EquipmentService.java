package com.coworkhub.service;

import com.coworkhub.domain.Equipment;
import com.coworkhub.dto.ApiMapper;
import com.coworkhub.dto.CatalogDtos;
import com.coworkhub.exception.BusinessRuleException;
import com.coworkhub.exception.DuplicateResourceException;
import com.coworkhub.exception.NotFoundException;
import com.coworkhub.repository.EquipmentRepository;
import com.coworkhub.repository.RoomRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class EquipmentService {

    private final EquipmentRepository equipmentRepository;
    private final RoomRepository roomRepository;

    public EquipmentService(EquipmentRepository equipmentRepository, RoomRepository roomRepository) {
        this.equipmentRepository = equipmentRepository;
        this.roomRepository = roomRepository;
    }

    @Transactional(readOnly = true)
    public List<CatalogDtos.EquipmentResponse> findAll() {
        return equipmentRepository.findAll(Sort.by("name")).stream()
                .map(ApiMapper::toEquipment)
                .toList();
    }

    @Transactional(readOnly = true)
    public CatalogDtos.EquipmentResponse findById(Long id) {
        return ApiMapper.toEquipment(getEntity(id));
    }

    @Transactional
    public CatalogDtos.EquipmentResponse create(CatalogDtos.EquipmentRequest request) {
        String name = request.name().trim();
        if (equipmentRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Ya existe un equipamiento con ese nombre");
        }
        Equipment equipment = new Equipment();
        equipment.setName(name);
        return ApiMapper.toEquipment(equipmentRepository.save(equipment));
    }

    @Transactional
    public CatalogDtos.EquipmentResponse update(Long id, CatalogDtos.EquipmentRequest request) {
        Equipment equipment = getEntity(id);
        String name = request.name().trim();
        if (equipmentRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new DuplicateResourceException("Ya existe un equipamiento con ese nombre");
        }
        equipment.setName(name);
        return ApiMapper.toEquipment(equipmentRepository.save(equipment));
    }

    @Transactional
    public void delete(Long id) {
        Equipment equipment = getEntity(id);
        if (roomRepository.countByEquipmentId(id) > 0) {
            throw new BusinessRuleException("RN-12", "No se puede eliminar un equipamiento usado por una sala");
        }
        equipmentRepository.delete(equipment);
    }

    public Equipment getEntity(Long id) {
        return equipmentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Equipamiento", id));
    }
}
