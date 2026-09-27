package ma.ensi.hmc.modules.flowboard.service;

import ma.ensi.hmc.core.exception.ConflictException;
import ma.ensi.hmc.core.exception.ResourceNotFoundException;
import ma.ensi.hmc.modules.appointments.model.AiTriage;
import ma.ensi.hmc.modules.appointments.model.Appointment;
import ma.ensi.hmc.modules.appointments.model.AppointmentStage;
import ma.ensi.hmc.modules.appointments.model.AppointmentStatus;
import ma.ensi.hmc.modules.appointments.model.AppointmentType;
import ma.ensi.hmc.modules.appointments.repository.AiTriageRepository;
import ma.ensi.hmc.modules.appointments.repository.AppointmentRepository;
import ma.ensi.hmc.modules.flowboard.dto.FlowBoardCardDTO;
import ma.ensi.hmc.modules.flowboard.dto.FlowBoardResponseDTO;
import ma.ensi.hmc.modules.infrastructure.model.Bed;
import ma.ensi.hmc.modules.infrastructure.model.BedStatus;
import ma.ensi.hmc.modules.infrastructure.model.ConsultationRoom;
import ma.ensi.hmc.modules.infrastructure.model.UrgencyRoomName;
import ma.ensi.hmc.modules.infrastructure.repository.BedRepository;
import ma.ensi.hmc.modules.infrastructure.repository.ConsultationRoomRepository;
import ma.ensi.hmc.modules.notifications.service.NotificationManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class FlowBoardService {

    private static final Map<AppointmentStage, UrgencyRoomName> STAGE_TO_ROOM = new EnumMap<>(AppointmentStage.class);
    static {
        STAGE_TO_ROOM.put(AppointmentStage.IN_URGENCY_ROOM, UrgencyRoomName.SALLE_D_URGENCE);
        STAGE_TO_ROOM.put(AppointmentStage.IN_SURGERY, UrgencyRoomName.BLOC_OPERATOIRE);
        STAGE_TO_ROOM.put(AppointmentStage.IN_ICU, UrgencyRoomName.REANIMATION);
        STAGE_TO_ROOM.put(AppointmentStage.IN_SURVEILLANCE, UrgencyRoomName.SALLE_DE_SURVEILLANCE);
    }

    private final AppointmentRepository appointmentRepository;
    private final AiTriageRepository aiTriageRepository;
    private final ConsultationRoomRepository consultationRoomRepository;
    private final BedRepository bedRepository;
    private final NotificationManager notificationManager;

    public FlowBoardService(AppointmentRepository appointmentRepository,
                             AiTriageRepository aiTriageRepository,
                             ConsultationRoomRepository consultationRoomRepository,
                             BedRepository bedRepository,
                             NotificationManager notificationManager) {
        this.appointmentRepository = appointmentRepository;
        this.aiTriageRepository = aiTriageRepository;
        this.consultationRoomRepository = consultationRoomRepository;
        this.bedRepository = bedRepository;
        this.notificationManager = notificationManager;
    }

    public FlowBoardResponseDTO getBoard() {
        List<Appointment> appointments = appointmentRepository
                .findByTypeAndCurrentStageNotOrderByIdAsc(AppointmentType.EMERGENCY, AppointmentStage.DECEASED);

        List<Long> appointmentIds = appointments.stream().map(Appointment::getId).collect(Collectors.toList());
        Map<Long, AiTriage> triageByAppointment = aiTriageRepository.findByAppointment_IdIn(appointmentIds).stream()
                .collect(Collectors.toMap(t -> t.getAppointment().getId(), t -> t));

        List<FlowBoardCardDTO> cards = appointments.stream()
                .map(a -> mapToCard(a, triageByAppointment.get(a.getId())))
                .collect(Collectors.toList());

        long recoveryTotal = 0;
        long recoveryOccupied = 0;
        for (ConsultationRoom room : consultationRoomRepository.findAll()) {
            if (UrgencyRoomName.SALLE_DE_SURVEILLANCE.getLabel().equalsIgnoreCase(room.getName())) {
                recoveryTotal += bedRepository.findByRoom_Id(room.getId()).size();
                recoveryOccupied += bedRepository.countByRoom_IdAndStatus(room.getId(), BedStatus.OCCUPIED);
            }
        }

        return FlowBoardResponseDTO.builder()
                .recoveryZoneOccupied(recoveryOccupied)
                .recoveryZoneTotal(recoveryTotal)
                .cards(cards)
                .build();
    }

    @Transactional
    public FlowBoardCardDTO transfer(Long appointmentId, AppointmentStage targetStage) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));

        if (appointment.getCurrentStage() == AppointmentStage.DISCHARGED
                || appointment.getCurrentStage() == AppointmentStage.DECEASED) {
            throw new ConflictException("This patient has already left the flow (discharged/deceased)");
        }
        if (appointment.getCurrentStage() == targetStage) {
            throw new ConflictException("Patient is already in this stage");
        }

        // Free the bed the patient currently occupies, if any
        if (appointment.getBed() != null) {
            Bed previousBed = appointment.getBed();
            previousBed.setStatus(BedStatus.AVAILABLE);
            bedRepository.save(previousBed);
            appointment.setBed(null);
        }

        UrgencyRoomName requiredRoom = STAGE_TO_ROOM.get(targetStage);
        if (requiredRoom != null) {
            ConsultationRoom room = consultationRoomRepository
                    .findFirstByDepartment_IdAndName(appointment.getDepartment().getId(), requiredRoom.getLabel())
                    .orElseThrow(() -> new ConflictException("No " + requiredRoom.getLabel() + " room configured for this department"));
            Bed bed = bedRepository.findFirstByRoom_IdAndStatusOrderByIdAsc(room.getId(), BedStatus.AVAILABLE)
                    .orElseThrow(() -> new ConflictException("No available bed in " + requiredRoom.getLabel()));
            bed.setStatus(BedStatus.OCCUPIED);
            bedRepository.save(bed);
            appointment.setBed(bed);
        }

        if (targetStage == AppointmentStage.DISCHARGED || targetStage == AppointmentStage.DECEASED) {
            appointment.setStatus(AppointmentStatus.COMPLETED);
            if (appointment.getEndedAt() == null) {
                appointment.setEndedAt(LocalDateTime.now());
            }
        }

        appointment.setCurrentStage(targetStage);
        Appointment saved = appointmentRepository.save(appointment);

        if (saved.getDoctor() != null) {
            String patientName = saved.getPatient().getFirstName() + " " + saved.getPatient().getLastName();
            notificationManager.dispatchNotification(
                    saved.getDoctor(),
                    "Patient transferred",
                    patientName + " was transferred to " + targetStage.name().replace('_', ' ') + ".",
                    "INFO");
        }

        AiTriage triage = aiTriageRepository.findByAppointment_Id(saved.getId()).orElse(null);
        return mapToCard(saved, triage);
    }

    private FlowBoardCardDTO mapToCard(Appointment a, AiTriage triage) {
        String locationLabel;
        String roomName = a.getBed() != null ? a.getBed().getRoom().getName() : null;
        String bedCode = a.getBed() != null ? a.getBed().getBedCode() : null;

        if (a.getCurrentStage() == AppointmentStage.WAITING) {
            locationLabel = "Hall";
        } else if (a.getCurrentStage() == AppointmentStage.DISCHARGED) {
            locationLabel = "Discharged";
        } else if (a.getCurrentStage() == AppointmentStage.DECEASED) {
            locationLabel = "Morgue";
        } else if (bedCode != null) {
            locationLabel = roomName != null ? roomName + " - " + bedCode : bedCode;
        } else {
            locationLabel = a.getCurrentStage().name();
        }

        return FlowBoardCardDTO.builder()
                .appointmentId(a.getId())
                .patientId(a.getPatient().getId())
                .patientName(a.getPatient().getFirstName() + " " + a.getPatient().getLastName())
                .reference("P-" + a.getPatient().getId() + a.getId())
                .urgencyScore(triage != null ? triage.getUrgencyScore() : null)
                .priorityLevel(triage != null ? triage.getPriorityLevel() : null)
                .doctorId(a.getDoctor() != null ? a.getDoctor().getId() : null)
                .doctorName(a.getDoctor() != null ? a.getDoctor().getFirstName() + " " + a.getDoctor().getLastName() : null)
                .stage(a.getCurrentStage().name())
                .locationLabel(locationLabel)
                .roomName(roomName)
                .bedCode(bedCode)
                .build();
    }
}
