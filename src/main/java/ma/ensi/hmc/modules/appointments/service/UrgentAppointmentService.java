package ma.ensi.hmc.modules.appointments.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.ensi.hmc.core.exception.ConflictException;
import ma.ensi.hmc.modules.appointments.dto.AppointmentResponseDTO;
import ma.ensi.hmc.modules.appointments.dto.UrgentAppointmentRequest;
import ma.ensi.hmc.modules.appointments.model.Appointment;
import ma.ensi.hmc.modules.appointments.model.AppointmentDocument;
import ma.ensi.hmc.modules.appointments.model.AppointmentStage;
import ma.ensi.hmc.modules.appointments.model.AppointmentStatus;
import ma.ensi.hmc.modules.appointments.model.AppointmentType;
import ma.ensi.hmc.modules.appointments.repository.AppointmentDocumentRepository;
import ma.ensi.hmc.modules.appointments.repository.AppointmentRepository;
import ma.ensi.hmc.modules.departments.model.Department;
import ma.ensi.hmc.modules.departments.repository.DepartmentRepository;
import ma.ensi.hmc.modules.infrastructure.model.Bed;
import ma.ensi.hmc.modules.infrastructure.model.BedStatus;
import ma.ensi.hmc.modules.infrastructure.model.UrgencyRoomName;
import ma.ensi.hmc.modules.infrastructure.repository.BedRepository;
import ma.ensi.hmc.modules.notifications.service.NotificationManager;
import ma.ensi.hmc.modules.users.model.Patient;
import ma.ensi.hmc.modules.users.model.Role;
import ma.ensi.hmc.modules.users.model.User;
import ma.ensi.hmc.modules.users.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class UrgentAppointmentService {

    private static final List<String> ALLOWED_CONTENT_TYPES = List.of(
            "application/pdf", "image/jpeg", "image/png", "image/webp");

    private static final List<AppointmentStatus> ACTIVE_STATUSES = List.of(
            AppointmentStatus.PENDING, 
            AppointmentStatus.TRIAGE_PENDING, 
            AppointmentStatus.WAITING_RECEPTION,
            AppointmentStatus.CONFIRMED, 
            AppointmentStatus.IN_PROGRESS,
            AppointmentStatus.WAITLIST
    );

    private final AppointmentRepository appointmentRepository;
    private final AppointmentDocumentRepository documentRepository;
    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final NotificationManager notificationManager;
    private final Cloudinary cloudinary;
    private final AppointmentDocumentTextExtractor documentTextExtractor;
    private final BedRepository bedRepository;

    @Transactional
    public AppointmentResponseDTO create(String patientEmail, UrgentAppointmentRequest request,
                                         List<MultipartFile> files) {
        log.info("🟢 [START] UrgentAppointmentService.create for patient: {}", patientEmail);
        
        User user = userRepository.findByEmail(patientEmail)
            .orElseThrow(() -> {
                log.error("Patient not found for email: {}", patientEmail);
                return new IllegalArgumentException("Patient not found");
            });
            
        if (!(user instanceof Patient patient)) {
            log.error("User {} is not a patient", user.getId());
            throw new IllegalArgumentException("Authenticated user is not a patient");
        }
        
        Department department = departmentRepository.findById(request.getDepartmentId())
                .orElseThrow(() -> {
                    log.error("Department not found for ID: {}", request.getDepartmentId());
                    return new IllegalArgumentException("Department not found");
                });

        log.info("Checking for existing active urgent visits for patient ID: {} in department ID: {}", patient.getId(), department.getId());
        boolean hasActiveUrgentVisit = appointmentRepository.existsByPatient_IdAndDepartment_IdAndTypeAndStatusIn(
                patient.getId(), department.getId(), AppointmentType.CONSULTATION, ACTIVE_STATUSES);

        if (hasActiveUrgentVisit) {
            log.warn("🟠 [CONFLICT] Patient {} already has an active urgent visit in Dept {}", patient.getId(), department.getId());
            throw new ConflictException("You already have an active urgent request in the " + department.getName() + " department.");
        }

        String symptoms = required(request.getEnteredSymptoms(), "enteredSymptoms");
        String reason = required(request.getVisitReason(), "visitReason");

        log.info("🔵 Validation passed. Saving urgent appointment object with null date/time for triage...");
        Appointment appointment = new Appointment();
        appointment.setPatient(patient);
        appointment.setDepartment(department);
        
        // ✅ Date and Time are set to null initially until AI triage / scheduler assigns a smart slot
        appointment.setAppointmentDate(null);
        appointment.setAppointmentTime(null);
        
        appointment.setIsReserveSlot(false);
        appointment.setType(AppointmentType.CONSULTATION);
        appointment.setVisitReason(reason);
        appointment.setEnteredSymptoms(symptoms);
        appointment.setCurrentStage(AppointmentStage.WAITING);
        appointment.setCreatedAt(LocalDateTime.now());
        appointment.setSubmittedAt(LocalDateTime.now());
        appointment.setEmergencyEnRoute(request.isEmergencyEnRoute());

        // ✅ If emergency en route, bypasses triage pending and goes to reception waiting queue
        appointment.setStatus(request.isEmergencyEnRoute()
                ? AppointmentStatus.WAITING_RECEPTION : AppointmentStatus.TRIAGE_PENDING);
        
        appointment = appointmentRepository.saveAndFlush(appointment);
        log.info("✅ Urgent appointment saved with TRIAGE_PENDING status. ID: {}", appointment.getId());

        if (files != null && !files.isEmpty()) {
            log.info("Processing {} uploaded files...", files.size());
            for (MultipartFile file : files) {
                if (file == null || file.isEmpty()) {
                    continue;
                }
                validateFile(file);
                Map<?, ?> result = upload(file);
                AppointmentDocument document = new AppointmentDocument();
                document.setAppointment(appointment);
                document.setCloudinaryUrl(result.get("secure_url").toString());
                document.setCloudinaryPublicId(result.get("public_id").toString());
                document.setOriginalFilename(file.getOriginalFilename() == null ? "document" : file.getOriginalFilename());
                document.setContentType(file.getContentType());
                document.setFileSizeBytes(file.getSize());
                
                log.info("Extracting text from document using AI RAG parser...");
                AppointmentDocumentTextExtractor.ExtractionResult extraction = documentTextExtractor.extract(file);
                document.setExtractionStatus(extraction.status());
                document.setExtractedText(extraction.text());
                document.setExtractionError(extraction.error());
                
                documentRepository.save(document);
                log.info("Document saved successfully to Cloudinary and DB.");
            }
        }

        if (request.isEmergencyEnRoute()) {
            log.info("Emergency En Route detected. Notifying clinical team immediately.");
            notifyClinicalTeam(appointment, "Emergency patient en route", "A patient reported a severe emergency and is on the way to the hospital.");
        } 

        return toResponse(appointment);
    }

    @Transactional(Transactional.TxType.SUPPORTS)
    public List<AppointmentResponseDTO> getReceptionQueue() {
        log.info("Fetching urgent appointments queue for reception.");
        return appointmentRepository.findByTypeAndStatusInOrderByCreatedAtAsc(
                        AppointmentType.CONSULTATION,
                        List.of(AppointmentStatus.WAITING_RECEPTION, AppointmentStatus.TRIAGE_PENDING))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public AppointmentResponseDTO assignBed(Long appointmentId, Long bedId, String notes) {
        log.info("🟢 [START] Assigning bed ID: {} to appointment ID: {}", bedId, appointmentId);
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> {
                    log.error("Appointment not found for ID: {}", appointmentId);
                    return new IllegalArgumentException("Appointment not found");
                });
                
        if (appointment.getType() != AppointmentType.CONSULTATION) {
            log.error("Attempted to assign urgency bed to non-urgent appointment ID: {}", appointmentId);
            throw new IllegalArgumentException("Only urgent appointments can receive an urgency bed");
        }
        if (appointment.getStatus() != AppointmentStatus.WAITING_RECEPTION) {
            log.error("Appointment ID: {} status is {}, expected WAITING_RECEPTION", appointmentId, appointment.getStatus());
            throw new IllegalArgumentException("This urgent appointment is not waiting for reception review");
        }

        Bed bed = bedRepository.findByIdAndStatus(bedId, BedStatus.AVAILABLE)
                .orElseThrow(() -> {
                    log.error("Bed ID: {} is not available or not found", bedId);
                    return new IllegalArgumentException("Bed is not available");
                });
                
        if (!bed.getRoom().getDepartment().getId().equals(appointment.getDepartment().getId())) {
            log.error("Bed ID: {} belongs to Dept ID: {}, but appointment is for Dept ID: {}", bedId, bed.getRoom().getDepartment().getId(), appointment.getDepartment().getId());
            throw new IllegalArgumentException("Bed belongs to another department");
        }
        if (bed.getRoom().getName() == null) {
            throw new IllegalArgumentException("Selected bed is not in an urgency room");
        }

        appointment.setBed(bed);
        appointment.setCurrentStage(stageForRoom(bed.getRoom().getName()));
        appointment.setStatus(AppointmentStatus.IN_PROGRESS);
        appointment.setAssignedAt(LocalDateTime.now());
        bed.setStatus(BedStatus.OCCUPIED);
        
        bedRepository.save(bed);
        appointmentRepository.save(appointment);
        log.info("✅ Bed assigned successfully.");

        notificationManager.dispatchNotification(
                appointment.getPatient(),
                "Emergency care started",
                "Reception has assigned you to " + bed.getRoom().getName() + " (" + bed.getBedCode() + ").",
                "CRITICAL");
        return toResponse(appointment);
    }

    private AppointmentStage stageForRoom(String roomName) {
        if (roomName == null) return AppointmentStage.IN_URGENCY_ROOM;
        UrgencyRoomName room = UrgencyRoomName.fromLabel(roomName);
        return switch (room) {
            case SALLE_D_URGENCE -> AppointmentStage.IN_URGENCY_ROOM;
            case BLOC_OPERATOIRE -> AppointmentStage.IN_SURGERY;
            case REANIMATION -> AppointmentStage.IN_ICU;
            case SALLE_DE_SURVEILLANCE -> AppointmentStage.IN_SURVEILLANCE;
        };
    }

    private Map<?, ?> upload(MultipartFile file) {
        try {
            log.info("Uploading file to Cloudinary: {}", file.getOriginalFilename());
            return cloudinary.uploader().upload(file.getBytes(), ObjectUtils.asMap(
                    "folder", "hmc/appointments", "resource_type", "auto"));
        } catch (IOException exception) {
            log.error("Cloudinary upload failed", exception);
            throw new IllegalStateException("Could not upload appointment document", exception);
        }
    }

    private void validateFile(MultipartFile file) {
        if (!ALLOWED_CONTENT_TYPES.contains(file.getContentType())) {
            log.warn("Invalid file content type: {}", file.getContentType());
            throw new IllegalArgumentException("Only PDF, JPEG, PNG and WEBP files are accepted");
        }
        if (file.getSize() > 10 * 1024 * 1024) {
            log.warn("File size exceeds 10MB limit: {} bytes", file.getSize());
            throw new IllegalArgumentException("Each document must be 10 MB or smaller");
        }
    }

    private void notifyClinicalTeam(Appointment appointment, String title, String message) {
        userRepository.findAllByRole(Role.DOCTOR).forEach(user -> notificationManager.dispatchNotification(user, title, message, "CRITICAL"));
        userRepository.findAllByRole(Role.RECEPTIONIST).forEach(user -> notificationManager.dispatchNotification(user, title, message, "CRITICAL"));
    }

    private String required(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        return value.trim();
    }

    private AppointmentResponseDTO toResponse(Appointment appointment) {
        return AppointmentResponseDTO.builder()
                .id(appointment.getId())
                .reference("APT-" + appointment.getId())
                .departmentId(appointment.getDepartment().getId())
                .departmentName(appointment.getDepartment().getName())
                .appointmentDate(appointment.getAppointmentDate())
                .appointmentTime(appointment.getAppointmentTime())
                .reason(appointment.getVisitReason())
                .type(appointment.getType() != null ? appointment.getType().name() : null)
                .status(appointment.getStatus() != null ? appointment.getStatus().name() : null)
                .currentStage(appointment.getCurrentStage() != null ? appointment.getCurrentStage().name() : null)
                .emergencyEnRoute(appointment.getEmergencyEnRoute())
                .bedId(appointment.getBed() == null ? null : appointment.getBed().getId())
                .bedCode(appointment.getBed() == null ? null : appointment.getBed().getBedCode())
                .createdAt(appointment.getCreatedAt())
                .build();
    }
}