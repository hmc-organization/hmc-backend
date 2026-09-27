package ma.ensi.hmc.modules.doctorworkspace.service;

import ma.ensi.hmc.core.exception.ConflictException;
import ma.ensi.hmc.core.exception.ResourceNotFoundException;
import ma.ensi.hmc.modules.appointments.model.Appointment;
import ma.ensi.hmc.modules.appointments.model.AppointmentStatus;
import ma.ensi.hmc.modules.appointments.model.AppointmentType;
import ma.ensi.hmc.modules.appointments.repository.AppointmentRepository;
import ma.ensi.hmc.modules.doctorworkspace.dto.*;
import ma.ensi.hmc.modules.doctorworkspace.model.Allergy;
import ma.ensi.hmc.modules.doctorworkspace.model.MedicalRecord;
import ma.ensi.hmc.modules.doctorworkspace.model.PatientAllergy;
import ma.ensi.hmc.modules.doctorworkspace.repository.AllergyRepository;
import ma.ensi.hmc.modules.doctorworkspace.repository.MedicalRecordRepository;
import ma.ensi.hmc.modules.doctorworkspace.repository.PatientAllergyRepository;
import ma.ensi.hmc.modules.users.model.Doctor;
import ma.ensi.hmc.modules.users.model.Patient;
import ma.ensi.hmc.modules.users.model.User;
import ma.ensi.hmc.modules.users.repository.DoctorRepository;
import ma.ensi.hmc.modules.users.repository.PatientRepository;
import ma.ensi.hmc.modules.users.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class DoctorWorkspaceService {

    private final AppointmentRepository appointmentRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final AllergyRepository allergyRepository;
    private final PatientAllergyRepository patientAllergyRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final UserRepository userRepository;

    public DoctorWorkspaceService(AppointmentRepository appointmentRepository,
                                   MedicalRecordRepository medicalRecordRepository,
                                   AllergyRepository allergyRepository,
                                   PatientAllergyRepository patientAllergyRepository,
                                   DoctorRepository doctorRepository,
                                   PatientRepository patientRepository,
                                   UserRepository userRepository) {
        this.appointmentRepository = appointmentRepository;
        this.medicalRecordRepository = medicalRecordRepository;
        this.allergyRepository = allergyRepository;
        this.patientAllergyRepository = patientAllergyRepository;
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
        this.userRepository = userRepository;
    }

    // ==============================
    // Agenda
    // ==============================

    public DoctorAgendaResponseDTO getAgenda(String doctorEmail, LocalDate date) {
        Doctor doctor = getDoctorByEmail(doctorEmail);
        LocalDate targetDate = date != null ? date : LocalDate.now();

        List<Appointment> appointments = appointmentRepository
                .findByDoctor_IdAndAppointmentDateOrderByAppointmentTimeAsc(doctor.getId(), targetDate);

        List<DoctorAgendaAppointmentDTO> appointmentDTOs = appointments.stream()
                .map(this::mapToAgendaDTO)
                .collect(Collectors.toList());

        long completedToday = appointments.stream()
                .filter(a -> a.getStatus() == AppointmentStatus.COMPLETED)
                .count();

        long waitingCount = appointments.stream()
                .filter(a -> a.getStatus() == AppointmentStatus.PENDING || a.getStatus() == AppointmentStatus.CONFIRMED)
                .count();

        Double avgConsultMinutes = appointments.stream()
                .filter(a -> a.getStatus() == AppointmentStatus.COMPLETED && a.getStartedAt() != null && a.getEndedAt() != null)
                .mapToLong(a -> ChronoUnit.MINUTES.between(a.getStartedAt(), a.getEndedAt()))
                .average()
                .stream().boxed().findFirst().orElse(null);

        LocalDateTime now = LocalDateTime.now();
        Appointment next = appointments.stream()
                .filter(a -> (a.getStatus() == AppointmentStatus.PENDING || a.getStatus() == AppointmentStatus.CONFIRMED))
                .filter(a -> a.getAppointmentTime() == null || !targetDate.isEqual(LocalDate.now())
                        || LocalDateTime.of(targetDate, a.getAppointmentTime()).isAfter(now))
                .findFirst()
                .orElse(null);

        DoctorAgendaStatsDTO stats = DoctorAgendaStatsDTO.builder()
                .appointmentsToday(appointments.size())
                .completedToday(completedToday)
                .waitingCount(waitingCount)
                .avgConsultMinutes(avgConsultMinutes)
                .nextPatientId(next != null ? next.getPatient().getId() : null)
                .nextPatientName(next != null ? next.getPatient().getFirstName() + " " + next.getPatient().getLastName() : null)
                .nextPatientTime(next != null && next.getAppointmentTime() != null
                        ? next.getAppointmentTime().format(DateTimeFormatter.ofPattern("HH:mm")) : null)
                .build();

        return DoctorAgendaResponseDTO.builder()
                .stats(stats)
                .appointments(appointmentDTOs)
                .build();
    }

    @Transactional
    public DoctorAgendaAppointmentDTO startConsultation(String doctorEmail, Long appointmentId) {
        Appointment appointment = getOwnedAppointment(doctorEmail, appointmentId);
        if (appointment.getStatus() == AppointmentStatus.COMPLETED || appointment.getStatus() == AppointmentStatus.CANCELLED) {
            throw new ConflictException("This appointment can no longer be started");
        }
        appointment.setStatus(AppointmentStatus.IN_PROGRESS);
        appointment.setStartedAt(LocalDateTime.now());
        return mapToAgendaDTO(appointmentRepository.save(appointment));
    }

    @Transactional
    public DoctorAgendaAppointmentDTO completeConsultation(String doctorEmail, Long appointmentId) {
        Appointment appointment = getOwnedAppointment(doctorEmail, appointmentId);
        appointment.setStatus(AppointmentStatus.COMPLETED);
        appointment.setEndedAt(LocalDateTime.now());
        if (appointment.getStartedAt() == null) {
            appointment.setStartedAt(appointment.getEndedAt());
        }
        return mapToAgendaDTO(appointmentRepository.save(appointment));
    }

    @Transactional
    public DoctorAgendaAppointmentDTO markNoShow(String doctorEmail, Long appointmentId) {
        Appointment appointment = getOwnedAppointment(doctorEmail, appointmentId);
        appointment.setStatus(AppointmentStatus.NO_SHOW);
        return mapToAgendaDTO(appointmentRepository.save(appointment));
    }

    @Transactional
    public DoctorAgendaAppointmentDTO cancelAppointment(String doctorEmail, Long appointmentId) {
        Appointment appointment = getOwnedAppointment(doctorEmail, appointmentId);
        appointment.setStatus(AppointmentStatus.CANCELLED);
        return mapToAgendaDTO(appointmentRepository.save(appointment));
    }

    // ==============================
    // My Patients
    // ==============================

    public List<DoctorPatientCardDTO> getMyPatients(String doctorEmail, String search) {
        Doctor doctor = getDoctorByEmail(doctorEmail);
        List<Appointment> appointments = appointmentRepository
                .findByDoctor_IdOrderByAppointmentDateDescAppointmentTimeDesc(doctor.getId());

        // Identify every distinct patient under this doctor's care (list is already ordered desc)
        Map<Long, Patient> patientsInOrder = new LinkedHashMap<>();
        // "Last seen" should reflect the most recent completed visit, not a future booking
        Map<Long, Appointment> lastCompletedByPatient = new LinkedHashMap<>();
        for (Appointment a : appointments) {
            if (a.getPatient() == null) continue;
            patientsInOrder.putIfAbsent(a.getPatient().getId(), a.getPatient());
            if (a.getStatus() == AppointmentStatus.COMPLETED) {
                lastCompletedByPatient.putIfAbsent(a.getPatient().getId(), a);
            }
        }

        String needle = search != null ? search.trim().toLowerCase() : null;

        return patientsInOrder.values().stream()
                .filter(p -> {
                    if (needle == null || needle.isEmpty()) return true;
                    String fullName = (p.getFirstName() + " " + p.getLastName()).toLowerCase();
                    return fullName.contains(needle) || (p.getCin() != null && p.getCin().toLowerCase().contains(needle));
                })
                .map(p -> {
                    Appointment lastCompleted = lastCompletedByPatient.get(p.getId());
                    MedicalRecord record = medicalRecordRepository.findByPatient_Id(p.getId()).orElse(null);
                    return DoctorPatientCardDTO.builder()
                            .id(p.getId())
                            .firstName(p.getFirstName())
                            .lastName(p.getLastName())
                            .cin(p.getCin())
                            .age(p.getDateOfBirth() != null ? Period.between(p.getDateOfBirth(), LocalDate.now()).getYears() : null)
                            .lastSeenDate(lastCompleted != null ? lastCompleted.getAppointmentDate() : null)
                            .lastReason(lastCompleted != null ? lastCompleted.getVisitReason() : null)
                            .bloodPressure(record != null ? record.getBloodPressure() : null)
                            .heartRate(record != null ? record.getHeartRate() : null)
                            .weight(record != null ? toDouble(record.getWeight()) : null)
                            .build();
                })
                .collect(Collectors.toList());
    }

    public DoctorPatientSummaryDTO getPatientSummary(String doctorEmail, Long patientId) {
        Doctor doctor = getDoctorByEmail(doctorEmail);
        Appointment anyVisit = appointmentRepository
                .findTop1ByDoctor_IdAndPatient_IdOrderByAppointmentDateDescAppointmentTimeDesc(doctor.getId(), patientId)
                .orElseThrow(() -> new AccessDeniedException("This patient is not under your care"));

        Appointment lastCompleted = appointmentRepository
                .findTop1ByDoctor_IdAndPatient_IdAndStatusOrderByAppointmentDateDescAppointmentTimeDesc(
                        doctor.getId(), patientId, AppointmentStatus.COMPLETED)
                .orElse(null);

        Patient patient = anyVisit.getPatient();
        MedicalRecord record = medicalRecordRepository.findByPatient_Id(patient.getId()).orElse(null);

        return DoctorPatientSummaryDTO.builder()
                .id(patient.getId())
                .firstName(patient.getFirstName())
                .lastName(patient.getLastName())
                .gender(patient.getGender() != null ? patient.getGender().name() : null)
                .dateOfBirth(patient.getDateOfBirth())
                .age(patient.getDateOfBirth() != null ? Period.between(patient.getDateOfBirth(), LocalDate.now()).getYears() : null)
                .cin(patient.getCin())
                .lastVisitDate(lastCompleted != null ? lastCompleted.getAppointmentDate() : null)
                .lastVisitReason(lastCompleted != null ? lastCompleted.getVisitReason() : null)
                .vitals(record != null ? mapToVitalsDTO(record) : VitalsDTO.builder().build())
                .clinicalNotes(record != null ? record.getClinicalNotes() : null)
                .build();
    }

    // ==============================
    // Workspace
    // ==============================

    public WorkspaceResponseDTO getWorkspace(String doctorEmail, Long appointmentId) {
        Appointment appointment = getOwnedAppointment(doctorEmail, appointmentId);
        Patient patient = appointment.getPatient();

        List<AllergyDTO> allergies = patientAllergyRepository.findByPatient_Id(patient.getId()).stream()
                .map(pa -> AllergyDTO.builder()
                        .id(pa.getAllergy().getId())
                        .name(pa.getAllergy().getName())
                        .severity(pa.getSeverity())
                        .build())
                .collect(Collectors.toList());

        MedicalRecord record = medicalRecordRepository.findByPatient_Id(patient.getId()).orElse(null);
        VitalsDTO vitals = record != null ? mapToVitalsDTO(record) : VitalsDTO.builder().build();
        String clinicalNotes = record != null ? record.getClinicalNotes() : null;

        Appointment lastVisit = appointmentRepository
                .findTop1ByPatient_IdAndStatusAndIdNotOrderByAppointmentDateDescAppointmentTimeDesc(
                        patient.getId(), AppointmentStatus.COMPLETED, appointment.getId())
                .orElse(null);

        WorkspacePatientDTO patientDTO = WorkspacePatientDTO.builder()
                .id(patient.getId())
                .firstName(patient.getFirstName())
                .lastName(patient.getLastName())
                .gender(patient.getGender() != null ? patient.getGender().name() : null)
                .dateOfBirth(patient.getDateOfBirth())
                .age(patient.getDateOfBirth() != null ? Period.between(patient.getDateOfBirth(), LocalDate.now()).getYears() : null)
                .cin(patient.getCin())
                .phone(patient.getPhone())
                .build();

        return WorkspaceResponseDTO.builder()
                .appointmentId(appointment.getId())
                .reference("APT-" + appointment.getId())
                .appointmentDate(appointment.getAppointmentDate())
                .appointmentTime(appointment.getAppointmentTime())
                .type(appointment.getType() != null ? appointment.getType().name() : null)
                .status(appointment.getStatus() != null ? appointment.getStatus().name() : null)
                .reason(appointment.getVisitReason())
                .startedAt(appointment.getStartedAt())
                .endedAt(appointment.getEndedAt())
                .patient(patientDTO)
                .lastVisitDate(lastVisit != null ? lastVisit.getAppointmentDate() : null)
                .allergies(allergies)
                .vitals(vitals)
                .clinicalNotes(clinicalNotes)
                .build();
    }

    @Transactional
    public VitalsDTO saveVitals(String doctorEmail, Long appointmentId, VitalsUpdateRequest request) {
        Appointment appointment = getOwnedAppointment(doctorEmail, appointmentId);
        MedicalRecord record = medicalRecordRepository.findByPatient_Id(appointment.getPatient().getId())
                .orElseGet(() -> {
                    MedicalRecord created = new MedicalRecord();
                    created.setPatient(appointment.getPatient());
                    return created;
                });

        record.setBloodPressure(request.getBloodPressure());
        record.setHeartRate(request.getHeartRate());
        record.setTemperature(toBigDecimal(request.getTemperature()));
        record.setWeight(toBigDecimal(request.getWeight()));
        record.setHeight(toBigDecimal(request.getHeight()));
        record.setSpo2(request.getSpo2());

        if (request.getWeight() != null && request.getHeight() != null && request.getHeight() > 0) {
            double heightMeters = request.getHeight() / 100.0;
            double bmi = request.getWeight() / (heightMeters * heightMeters);
            record.setBmi(toBigDecimal(Math.round(bmi * 10.0) / 10.0));
        }
        record.setLastUpdated(LocalDateTime.now());

        return mapToVitalsDTO(medicalRecordRepository.save(record));
    }

    @Transactional
    public String saveClinicalNotes(String doctorEmail, Long appointmentId, ClinicalNotesUpdateRequest request) {
        Appointment appointment = getOwnedAppointment(doctorEmail, appointmentId);
        MedicalRecord record = medicalRecordRepository.findByPatient_Id(appointment.getPatient().getId())
                .orElseGet(() -> {
                    MedicalRecord created = new MedicalRecord();
                    created.setPatient(appointment.getPatient());
                    return created;
                });
        record.setClinicalNotes(request.getNotes());
        record.setLastUpdated(LocalDateTime.now());
        return medicalRecordRepository.save(record).getClinicalNotes();
    }

    @Transactional
    public AllergyDTO addAllergy(String doctorEmail, Long appointmentId, AllergyAddRequest request) {
        Appointment appointment = getOwnedAppointment(doctorEmail, appointmentId);
        Patient patient = appointment.getPatient();

        Allergy allergy = allergyRepository.findByNameIgnoreCase(request.getName().trim())
                .orElseGet(() -> {
                    Allergy created = new Allergy();
                    created.setName(request.getName().trim());
                    return allergyRepository.save(created);
                });

        PatientAllergy patientAllergy = patientAllergyRepository
                .findByPatient_IdAndAllergy_Id(patient.getId(), allergy.getId())
                .orElseGet(PatientAllergy::new);
        patientAllergy.setPatient(patient);
        patientAllergy.setAllergy(allergy);
        patientAllergy.setSeverity(request.getSeverity());
        patientAllergyRepository.save(patientAllergy);

        return AllergyDTO.builder()
                .id(allergy.getId())
                .name(allergy.getName())
                .severity(patientAllergy.getSeverity())
                .build();
    }

    @Transactional
    public DoctorAgendaAppointmentDTO scheduleFollowUp(String doctorEmail, Long appointmentId, FollowUpRequest request) {
        Appointment original = getOwnedAppointment(doctorEmail, appointmentId);

        if (appointmentRepository.existsByDoctor_IdAndAppointmentDateAndAppointmentTimeAndTypeInAndStatusNot(
                original.getDoctor().getId(), request.getDate(), request.getTime(),
                java.util.List.of(AppointmentType.CONSULTATION, AppointmentType.FOLLOW_UP), AppointmentStatus.CANCELLED)) {
            throw new ConflictException("This slot was just booked, please choose another one");
        }

        Appointment followUp = new Appointment();
        followUp.setPatient(original.getPatient());
        followUp.setDepartment(original.getDepartment());
        followUp.setDoctor(original.getDoctor());
        followUp.setAppointmentDate(request.getDate());
        followUp.setAppointmentTime(request.getTime());
        followUp.setType(AppointmentType.FOLLOW_UP);
        followUp.setVisitReason("Follow-up for APT-" + original.getId());
        followUp.setEnteredSymptoms(original.getEnteredSymptoms());
        followUp.setStatus(AppointmentStatus.CONFIRMED);
        followUp.setCreatedAt(LocalDateTime.now());
        followUp.setSubmittedAt(LocalDateTime.now());

        return mapToAgendaDTO(appointmentRepository.save(followUp));
    }

    // ==============================
    // Helpers
    // ==============================

    private Appointment getOwnedAppointment(String doctorEmail, Long appointmentId) {
        Doctor doctor = getDoctorByEmail(doctorEmail);
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
        if (appointment.getDoctor() == null || !appointment.getDoctor().getId().equals(doctor.getId())) {
            throw new AccessDeniedException("This appointment does not belong to you");
        }
        return appointment;
    }

    private Doctor getDoctorByEmail(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return doctorRepository.findById(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor profile not found"));
    }

    private DoctorAgendaAppointmentDTO mapToAgendaDTO(Appointment a) {
        return DoctorAgendaAppointmentDTO.builder()
                .id(a.getId())
                .reference("APT-" + a.getId())
                .patientId(a.getPatient() != null ? a.getPatient().getId() : null)
                .patientName(a.getPatient() != null ? a.getPatient().getFirstName() + " " + a.getPatient().getLastName() : null)
                .appointmentDate(a.getAppointmentDate())
                .appointmentTime(a.getAppointmentTime())
                .type(a.getType() != null ? a.getType().name() : null)
                .status(a.getStatus() != null ? a.getStatus().name() : null)
                .reason(a.getVisitReason())
                .build();
    }

    private VitalsDTO mapToVitalsDTO(MedicalRecord record) {
        return VitalsDTO.builder()
                .bloodPressure(record.getBloodPressure())
                .heartRate(record.getHeartRate())
                .temperature(toDouble(record.getTemperature()))
                .weight(toDouble(record.getWeight()))
                .height(toDouble(record.getHeight()))
                .spo2(record.getSpo2())
                .bmi(toDouble(record.getBmi()))
                .build();
    }

    private java.math.BigDecimal toBigDecimal(Double value) {
        return value != null ? java.math.BigDecimal.valueOf(value) : null;
    }

    private Double toDouble(java.math.BigDecimal value) {
        return value != null ? value.doubleValue() : null;
    }
}
