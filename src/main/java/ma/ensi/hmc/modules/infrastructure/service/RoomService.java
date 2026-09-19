package ma.ensi.hmc.modules.infrastructure.service;

import ma.ensi.hmc.core.exception.ConflictException;
import ma.ensi.hmc.core.exception.ResourceNotFoundException;
import ma.ensi.hmc.modules.departments.model.Department;
import ma.ensi.hmc.modules.departments.repository.DepartmentRepository;
import ma.ensi.hmc.modules.infrastructure.dto.*;
import ma.ensi.hmc.modules.infrastructure.model.Bed;
import ma.ensi.hmc.modules.infrastructure.model.BedStatus;
import ma.ensi.hmc.modules.infrastructure.model.ConsultationRoom;
import ma.ensi.hmc.modules.infrastructure.model.RoomStatus;
import ma.ensi.hmc.modules.infrastructure.model.RoomType;
import ma.ensi.hmc.modules.infrastructure.model.UrgencyRoomName;
import ma.ensi.hmc.modules.infrastructure.repository.BedRepository;
import ma.ensi.hmc.modules.infrastructure.repository.ConsultationRoomRepository;
import ma.ensi.hmc.modules.users.model.Doctor;
import ma.ensi.hmc.modules.users.repository.DoctorRepository;
import org.springframework.context.annotation.Lazy;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class RoomService {

    private static final int MAX_CAPACITY = 20;
    private static final int MAX_CODE_GENERATION_ATTEMPTS = 3;

    private final ConsultationRoomRepository roomRepository;
    private final BedRepository bedRepository;
    private final DepartmentRepository departmentRepository;
    private final DoctorRepository doctorRepository;
    private final RoomService self;

    public RoomService(ConsultationRoomRepository roomRepository,
                        BedRepository bedRepository,
                        DepartmentRepository departmentRepository,
                        DoctorRepository doctorRepository,
                        @Lazy RoomService self) {
        this.roomRepository = roomRepository;
        this.bedRepository = bedRepository;
        this.departmentRepository = departmentRepository;
        this.doctorRepository = doctorRepository;
        this.self = self;
    }

    @Transactional
    public RoomResponseDTO createRoom(RoomCreateRequest req) {
        if (req.getDepartmentId() == null) {
            throw new RuntimeException("department_id is required");
        }
        Department department = departmentRepository.findById(req.getDepartmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));
        if (department.getCode() == null || department.getCode().isBlank()) {
            throw new RuntimeException("Department has no code configured; cannot generate a room code");
        }

        RoomType type;
        try {
            type = RoomType.valueOf(req.getRoomType() == null ? "" : req.getRoomType().trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new RuntimeException("room_type must be CONSULTATION or URGENCY");
        }

        String name = null;
        Doctor headDoctor = null;
        Integer capacite;

        if (type == RoomType.CONSULTATION) {
            if (req.getHeadDoctorId() == null) {
                throw new RuntimeException("head_doctor_id is required for a CONSULTATION room");
            }
            headDoctor = doctorRepository.findById(req.getHeadDoctorId())
                    .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));
            capacite = 0;
        } else {
            UrgencyRoomName urgencyName;
            try {
                urgencyName = UrgencyRoomName.fromLabel(req.getName());
            } catch (IllegalArgumentException e) {
                throw new RuntimeException("name must be one of: Salle d'urgence, Bloc Operatoire, Reanimation, Salle de Surveillance");
            }
            name = urgencyName.getLabel();

            if (urgencyName == UrgencyRoomName.BLOC_OPERATOIRE) {
                capacite = 0;
            } else {
                if (req.getCapacite() == null) {
                    throw new RuntimeException("capacite is required for this URGENCY room");
                }
                if (req.getCapacite() <= 0 || req.getCapacite() > MAX_CAPACITY) {
                    throw new RuntimeException("capacite must be between 1 and " + MAX_CAPACITY);
                }
                capacite = req.getCapacite();
            }
        }

        RoomStatus status = parseRoomStatus(req.getStatus(), RoomStatus.ACTIVE);

        ConsultationRoom saved = null;
        for (int attempt = 1; attempt <= MAX_CODE_GENERATION_ATTEMPTS; attempt++) {
            try {
                saved = self.attemptCreateRoomAndBeds(department, type, name, headDoctor, capacite, req.getNotes(), status);
                break;
            } catch (DataIntegrityViolationException e) {
                if (attempt == MAX_CODE_GENERATION_ATTEMPTS) {
                    throw new RuntimeException("Failed to generate a unique room code, please retry");
                }
            }
        }

        return mapToDTO(saved);
    }

    /**
     * Runs in its own transaction (REQUIRES_NEW) so that a unique-constraint clash on room_code
     * (concurrent creation racing on the same department+type sequence number) only rolls back
     * this attempt, letting the caller retry with a freshly recomputed sequence number instead of
     * poisoning the whole outer transaction.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public ConsultationRoom attemptCreateRoomAndBeds(Department department, RoomType type, String name,
                                                       Doctor headDoctor, Integer capacite, String notes,
                                                       RoomStatus status) {
        String prefix = type == RoomType.CONSULTATION ? "CONS" : "URG";
        int nextSeq = roomRepository.findByDepartment_IdAndRoomType(department.getId(), type).stream()
                .mapToInt(r -> extractSequence(r.getRoomCode()))
                .max()
                .orElse(0) + 1;
        String roomCode = String.format("%s-%s-%02d", prefix, department.getCode(), nextSeq);

        ConsultationRoom room = new ConsultationRoom();
        room.setDepartment(department);
        room.setRoomCode(roomCode);
        room.setRoomType(type);
        room.setName(name);
        room.setCapacite(capacite);
        room.setHeadDoctor(headDoctor);
        room.setStatus(status);
        room.setNotes(notes);

        ConsultationRoom saved = roomRepository.saveAndFlush(room);

        if (type == RoomType.URGENCY && capacite != null && capacite > 0) {
            for (int i = 1; i <= capacite; i++) {
                Bed bed = new Bed();
                bed.setRoom(saved);
                bed.setBedCode(String.format("BED-%s-%02d", roomCode, i));
                bed.setStatus(BedStatus.AVAILABLE);
                bedRepository.save(bed);
            }
        }

        return saved;
    }

    public List<String> getUrgencyRoomNames() {
        return java.util.Arrays.stream(UrgencyRoomName.values())
                .map(UrgencyRoomName::getLabel)
                .collect(Collectors.toList());
    }

    public RoomStatsDTO getStats() {
        return RoomStatsDTO.builder()
                .totalRooms(roomRepository.count())
                .urgencyRooms(roomRepository.countByRoomType(RoomType.URGENCY))
                .consultationRooms(roomRepository.countByRoomType(RoomType.CONSULTATION))
                .totalBeds(bedRepository.count())
                .availableBeds(bedRepository.countByStatus(BedStatus.AVAILABLE))
                .build();
    }

    public List<RoomResponseDTO> getRooms(Long departmentId, String type) {
        RoomType typeFilter = null;
        if (type != null && !type.isBlank()) {
            try {
                typeFilter = RoomType.valueOf(type.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new RuntimeException("type must be CONSULTATION or URGENCY");
            }
        }
        return roomRepository.search(departmentId, typeFilter).stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    public RoomResponseDTO getRoomById(Long id) {
        return mapToDTO(findRoomOrThrow(id));
    }

    @Transactional
    public RoomResponseDTO updateRoom(Long id, RoomUpdateRequest req) {
        ConsultationRoom room = findRoomOrThrow(id);

        if (req.getStatus() != null) {
            room.setStatus(parseRoomStatus(req.getStatus(), null));
        }
        if (req.getNotes() != null) {
            room.setNotes(req.getNotes());
        }

        if (room.getRoomType() == RoomType.CONSULTATION) {
            if (req.getCapacite() != null) {
                throw new RuntimeException("capacite cannot be set on a CONSULTATION room");
            }
            if (req.getHeadDoctorId() != null) {
                Doctor doctor = doctorRepository.findById(req.getHeadDoctorId())
                        .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));
                room.setHeadDoctor(doctor);
            }
        } else {
            if (req.getHeadDoctorId() != null) {
                throw new RuntimeException("head_doctor_id cannot be set on an URGENCY room");
            }
            if (req.getCapacite() != null) {
                boolean isBloc = UrgencyRoomName.BLOC_OPERATOIRE.getLabel().equalsIgnoreCase(room.getName());
                if (isBloc) {
                    throw new RuntimeException("capacite cannot be changed for Bloc Operatoire (always 0)");
                }
                adjustBeds(room, req.getCapacite());
                room.setCapacite(req.getCapacite());
            }
        }

        return mapToDTO(roomRepository.save(room));
    }

    private void adjustBeds(ConsultationRoom room, int newCapacite) {
        if (newCapacite <= 0 || newCapacite > MAX_CAPACITY) {
            throw new RuntimeException("capacite must be between 1 and " + MAX_CAPACITY);
        }
        List<Bed> beds = bedRepository.findByRoom_IdOrderByIdAsc(room.getId());
        int currentCapacite = beds.size();

        if (newCapacite < currentCapacite) {
            int toRemove = currentCapacite - newCapacite;
            List<Bed> available = beds.stream()
                    .filter(b -> b.getStatus() == BedStatus.AVAILABLE)
                    .collect(Collectors.toList());
            if (available.size() < toRemove) {
                throw new ConflictException("Cannot reduce capacity: some beds to remove are OCCUPIED or RESERVED");
            }
            List<Bed> toDelete = available.subList(available.size() - toRemove, available.size());
            bedRepository.deleteAll(toDelete);
        } else if (newCapacite > currentCapacite) {
            int toAdd = newCapacite - currentCapacite;
            for (int i = 1; i <= toAdd; i++) {
                Bed bed = new Bed();
                bed.setRoom(room);
                bed.setBedCode(String.format("BED-%s-%02d", room.getRoomCode(), currentCapacite + i));
                bed.setStatus(BedStatus.AVAILABLE);
                bedRepository.save(bed);
            }
        }
    }

    @Transactional
    public void deleteRoom(Long id) {
        ConsultationRoom room = findRoomOrThrow(id);
        long occupied = bedRepository.countByRoom_IdAndStatus(id, BedStatus.OCCUPIED);
        if (occupied > 0) {
            throw new ConflictException("Cannot delete room: it has occupied beds");
        }
        roomRepository.delete(room);
    }

    public List<BedDTO> getBeds(Long roomId) {
        findRoomOrThrow(roomId);
        return bedRepository.findByRoom_IdOrderByIdAsc(roomId).stream()
                .map(this::mapBedToDTO)
                .collect(Collectors.toList());
    }

    @Transactional
    public BedDTO addBed(Long roomId) {
        ConsultationRoom room = findRoomOrThrow(roomId);

        if (room.getRoomType() != RoomType.URGENCY) {
            throw new RuntimeException("Beds can only be added to URGENCY rooms");
        }
        int capacite = room.getCapacite() != null ? room.getCapacite() : 0;
        if (capacite <= 0) {
            throw new RuntimeException("This room does not allow beds (capacite is 0)");
        }

        List<Bed> existing = bedRepository.findByRoom_IdOrderByIdAsc(roomId);
        if (existing.size() >= capacite) {
            throw new ConflictException("Cannot add bed: room capacity (" + capacite + ") already reached");
        }

        int nextSeq = existing.stream()
                .mapToInt(b -> extractSequence(b.getBedCode()))
                .max()
                .orElse(0) + 1;

        Bed bed = new Bed();
        bed.setRoom(room);
        bed.setBedCode(String.format("BED-%s-%02d", room.getRoomCode(), nextSeq));
        bed.setStatus(BedStatus.AVAILABLE);
        return mapBedToDTO(bedRepository.save(bed));
    }

    @Transactional
    public BedDTO updateBed(Long bedId, BedUpdateRequest req) {
        Bed bed = bedRepository.findById(bedId)
                .orElseThrow(() -> new ResourceNotFoundException("Bed not found"));

        if (req.getBedCode() != null && !req.getBedCode().isBlank()) {
            bed.setBedCode(req.getBedCode().trim());
        }
        if (req.getStatus() != null) {
            BedStatus status;
            try {
                status = BedStatus.valueOf(req.getStatus().trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new RuntimeException("status must be AVAILABLE, OCCUPIED or RESERVED");
            }
            bed.setStatus(status);
        }

        return mapBedToDTO(bedRepository.save(bed));
    }

    @Transactional
    public void deleteBed(Long bedId) {
        Bed bed = bedRepository.findById(bedId)
                .orElseThrow(() -> new ResourceNotFoundException("Bed not found"));
        if (bed.getStatus() == BedStatus.OCCUPIED || bed.getStatus() == BedStatus.RESERVED) {
            throw new ConflictException("Cannot delete bed: it is " + bed.getStatus());
        }
        bedRepository.delete(bed);
    }

    @Transactional
    public BedDTO updateBedStatus(Long bedId, BedStatusUpdateRequest req) {
        Bed bed = bedRepository.findById(bedId)
                .orElseThrow(() -> new ResourceNotFoundException("Bed not found"));
        BedStatus status;
        try {
            status = BedStatus.valueOf(req.getStatus() == null ? "" : req.getStatus().trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new RuntimeException("status must be AVAILABLE, OCCUPIED or RESERVED");
        }
        bed.setStatus(status);
        return mapBedToDTO(bedRepository.save(bed));
    }

    private int extractSequence(String roomCode) {
        if (roomCode == null) {
            return 0;
        }
        int lastDash = roomCode.lastIndexOf('-');
        if (lastDash == -1) {
            return 0;
        }
        try {
            return Integer.parseInt(roomCode.substring(lastDash + 1));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private ConsultationRoom findRoomOrThrow(Long id) {
        return roomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found"));
    }

    private RoomStatus parseRoomStatus(String status, RoomStatus fallback) {
        if (status == null || status.isBlank()) {
            return fallback;
        }
        try {
            return RoomStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new RuntimeException("status must be ACTIVE or INACTIVE");
        }
    }

    private BedDTO mapBedToDTO(Bed bed) {
        return BedDTO.builder()
                .id(bed.getId())
                .bedCode(bed.getBedCode())
                .status(bed.getStatus() != null ? bed.getStatus().toString() : null)
                .build();
    }

    private RoomResponseDTO mapToDTO(ConsultationRoom room) {
        RoomResponseDTO.RoomResponseDTOBuilder builder = RoomResponseDTO.builder()
                .id(room.getId())
                .departmentId(room.getDepartment().getId())
                .departmentName(room.getDepartment().getName())
                .roomCode(room.getRoomCode())
                .roomType(room.getRoomType().toString())
                .name(room.getName())
                .capacite(room.getCapacite())
                .headDoctorId(room.getHeadDoctor() != null ? room.getHeadDoctor().getId() : null)
                .headDoctorName(room.getHeadDoctor() != null
                        ? room.getHeadDoctor().getFirstName() + " " + room.getHeadDoctor().getLastName()
                        : null)
                .status(room.getStatus() != null ? room.getStatus().toString() : null)
                .notes(room.getNotes());

        if (room.getRoomType() == RoomType.URGENCY) {
            List<Bed> beds = bedRepository.findByRoom_Id(room.getId());
            long available = beds.stream().filter(b -> b.getStatus() == BedStatus.AVAILABLE).count();
            long occupied = beds.stream().filter(b -> b.getStatus() == BedStatus.OCCUPIED).count();
            long reserved = beds.stream().filter(b -> b.getStatus() == BedStatus.RESERVED).count();
            builder.bedsSummary(BedsSummaryDTO.builder()
                    .total(beds.size())
                    .available(available)
                    .occupied(occupied)
                    .reserved(reserved)
                    .build());
        }

        return builder.build();
    }
}
