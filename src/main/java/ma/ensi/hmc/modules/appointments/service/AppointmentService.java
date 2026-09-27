package ma.ensi.hmc.modules.appointments.service;

import lombok.extern.slf4j.Slf4j;
import ma.ensi.hmc.core.exception.ConflictException;
import ma.ensi.hmc.core.exception.ResourceNotFoundException;
import ma.ensi.hmc.modules.appointments.dto.AppointmentCreateRequest;
import ma.ensi.hmc.modules.appointments.dto.AppointmentResponseDTO;
import ma.ensi.hmc.modules.appointments.dto.AvailableDepartmentDTO;
import ma.ensi.hmc.modules.appointments.dto.AvailableDoctorDTO;
import ma.ensi.hmc.modules.appointments.dto.AvailableSlotDTO;
import ma.ensi.hmc.modules.appointments.dto.MonthlyVisitDTO;
import ma.ensi.hmc.modules.departments.model.DepartmentStatus;
import ma.ensi.hmc.modules.appointments.model.Appointment;
import ma.ensi.hmc.modules.appointments.model.AppointmentStatus;
import ma.ensi.hmc.modules.appointments.model.AppointmentType;
import ma.ensi.hmc.modules.appointments.repository.AppointmentRepository;
import ma.ensi.hmc.modules.departments.model.Department;
import ma.ensi.hmc.modules.departments.repository.DepartmentRepository;
import ma.ensi.hmc.modules.notifications.service.NotificationManager;
import ma.ensi.hmc.modules.users.model.Doctor;
import ma.ensi.hmc.modules.users.model.DoctorGrade;
import ma.ensi.hmc.modules.users.model.Patient;
import ma.ensi.hmc.modules.users.model.User;
import ma.ensi.hmc.modules.users.repository.DoctorRepository;
import ma.ensi.hmc.modules.users.repository.PatientRepository;
import ma.ensi.hmc.modules.users.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
public class AppointmentService {

    private static final List<DoctorGrade> SCHEDULED_VISIT_GRADES = List.of(DoctorGrade.INTERNE, DoctorGrade.RESIDENT);

    private static final List<LocalTime> WORKING_SLOTS = List.of(
            LocalTime.of(9, 0), LocalTime.of(9, 30), LocalTime.of(10, 0), LocalTime.of(10, 30),
            LocalTime.of(11, 0), LocalTime.of(11, 30),
            LocalTime.of(14, 0), LocalTime.of(14, 30), LocalTime.of(15, 0), LocalTime.of(15, 30),
            LocalTime.of(16, 0), LocalTime.of(16, 30)
    );

    private static final List<AppointmentStatus> ACTIVE_STATUSES = List.of(
            AppointmentStatus.PENDING,
            AppointmentStatus.TRIAGE_PENDING,
            AppointmentStatus.WAITING_RECEPTION,
            AppointmentStatus.CONFIRMED,
            AppointmentStatus.IN_PROGRESS,
            AppointmentStatus.WAITLIST
    );

    private final AppointmentRepository appointmentRepository;
    private final DepartmentRepository departmentRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final UserRepository userRepository;
    private final NotificationManager notificationManager;

    public AppointmentService(AppointmentRepository appointmentRepository,
                               DepartmentRepository departmentRepository,
                               DoctorRepository doctorRepository,
                               PatientRepository patientRepository,
                               UserRepository userRepository,
                               NotificationManager notificationManager) {
        this.appointmentRepository = appointmentRepository;
        this.departmentRepository = departmentRepository;
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
        this.userRepository = userRepository;
        this.notificationManager = notificationManager;
    }

    private static class SlotDateTime {
        final LocalDate date;
        final LocalTime time;
        SlotDateTime(LocalDate date, LocalTime time) {
            this.date = date;
            this.time = time;
        }
    }

    private SlotDateTime findNextAvailableUrgentSlot(Long departmentId) {
        LocalDate candidateDate = LocalDate.now().plusDays(1);
        
        for (int dayOffset = 0; dayOffset < 30; dayOffset++) {
            if (candidateDate.getDayOfWeek() == DayOfWeek.SATURDAY || candidateDate.getDayOfWeek() == DayOfWeek.SUNDAY) {
                candidateDate = candidateDate.plusDays(1);
                continue;
            }

            final LocalDate checkDate = candidateDate;
            Set<LocalTime> bookedSlots = appointmentRepository
                    .findByAppointmentDateBetweenOrderByAppointmentDateAscAppointmentTimeAsc(checkDate, checkDate)
                    .stream()
                    .filter(a -> a.getDepartment() != null && a.getDepartment().getId().equals(departmentId))
                    .filter(a -> a.getStatus() != AppointmentStatus.CANCELLED && a.getStatus() != AppointmentStatus.REJECTED)
                    .map(Appointment::getAppointmentTime)
                    .filter(t -> t != null)
                    .collect(Collectors.toSet());

            for (LocalTime slot : WORKING_SLOTS) {
                if (!bookedSlots.contains(slot)) {
                    log.info("Found first available slot for dept ID {}: {} at {}", departmentId, checkDate, slot);
                    return new SlotDateTime(checkDate, slot);
                }
            }

            candidateDate = candidateDate.plusDays(1);
        }

        return new SlotDateTime(LocalDate.now().plusDays(1), LocalTime.of(9, 0));
    }

    public List<AvailableDepartmentDTO> getAvailableDepartments() {
        log.info("Fetching available departments from DB...");
        return departmentRepository.findByStatusOrderByNameAsc(DepartmentStatus.ACTIVE).stream()
                .map(d -> AvailableDepartmentDTO.builder()
                        .id(d.getId())
                        .name(d.getName())
                        .build())
                .collect(Collectors.toList());
    }

    public List<AvailableDoctorDTO> getAvailableDoctors(Long departmentId) {
        log.info("Fetching available doctors for department ID: {}", departmentId);
        if (departmentId == null) {
            log.error("DepartmentId provided is null");
            throw new RuntimeException("departmentId is required");
        }
        Department department = departmentRepository.findById(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));
                
        if (department.getStatus() != DepartmentStatus.ACTIVE) {
            log.warn("Department '{}' is not ACTIVE.", department.getName());
            throw new RuntimeException("This department is not open for scheduled consultations");
        }

        return doctorRepository.findByDepartment_IdAndGradeIn(departmentId, SCHEDULED_VISIT_GRADES).stream()
                .map(d -> AvailableDoctorDTO.builder()
                        .id(d.getId())
                        .firstName(d.getFirstName())
                        .lastName(d.getLastName())
                        .specialty(d.getSpecialty())
                        .grade(d.getGrade() != null ? d.getGrade().getLabel() : null)
                        .build())
                .collect(Collectors.toList());
    }

    public List<AvailableSlotDTO> getAvailableSlots(Long doctorId, LocalDate date, boolean restrictToJuniorGrades) {
        log.info("Fetching available slots for Doctor ID: {} on {}", doctorId, date);
        if (doctorId == null || date == null) {
            throw new RuntimeException("doctorId and date are required");
        }
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));
        if (restrictToJuniorGrades && SCHEDULED_VISIT_GRADES.stream().noneMatch(g -> g == doctor.getGrade())) {
            log.warn("Doctor {} is not eligible for scheduled consultations (Grade: {})", doctor.getLastName(), doctor.getGrade());
            throw new RuntimeException("This doctor is not available for scheduled consultations");
        }
        if (date.isBefore(LocalDate.now())) {
            log.warn("Requested date {} is in the past", date);
            throw new RuntimeException("Cannot fetch slots for a past date");
        }

        boolean closed = restrictToJuniorGrades
                ? (date.getDayOfWeek() == DayOfWeek.SATURDAY || date.getDayOfWeek() == DayOfWeek.SUNDAY)
                : date.getDayOfWeek() == DayOfWeek.SUNDAY;
        if (closed) {
            log.info("Requested date {} is a weekend. Returning empty.", date);
            return List.of();
        }

        Set<LocalTime> bookedTimes = appointmentRepository
                .findByDoctor_IdAndAppointmentDateAndTypeAndStatusNot(doctorId, date, AppointmentType.CONSULTATION, AppointmentStatus.CANCELLED)
                .stream()
                .map(Appointment::getAppointmentTime)
                .collect(Collectors.toSet());

        log.info("Found {} booked slots for Doctor ID: {} on {}", bookedTimes.size(), doctorId, date);

        List<AvailableSlotDTO> slots = new ArrayList<>();
        for (LocalTime time : WORKING_SLOTS) {
            slots.add(AvailableSlotDTO.builder()
                    .time(time)
                    .available(!bookedTimes.contains(time))
                    .build());
        }
        return slots;
    }

    @Transactional
    public AppointmentResponseDTO createAppointment(String patientEmail, AppointmentCreateRequest req) {
        log.info("🟢 [START] Creating appointment for Patient Email: {}", patientEmail);
        Patient patient = getPatientByEmail(patientEmail);
        return createAppointmentInternal(patient, req, true);
    }

    @Transactional
    public AppointmentResponseDTO createAppointmentForPatient(AppointmentCreateRequest req) {
        log.info("🟢 [START] Creating RECEPTION appointment for Patient ID: {}", req.getPatientId());
        if (req.getPatientId() == null) {
            throw new RuntimeException("patientId is required");
        }
        Patient patient = patientRepository.findById(req.getPatientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));
        return createAppointmentInternal(patient, req, false);
    }

    private AppointmentResponseDTO createAppointmentInternal(Patient patient, AppointmentCreateRequest req, boolean restrictToJuniorGrades) {
        if (req.getDepartmentId() == null) throw new RuntimeException("departmentId is required");
        
        Department department = departmentRepository.findById(req.getDepartmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));
                
        if (department.getStatus() != DepartmentStatus.ACTIVE) {
            log.warn("Department '{}' is inactive.", department.getName());
            throw new RuntimeException("This department is not open for scheduled consultations");
        }

        boolean hasActiveScheduledVisit = appointmentRepository.existsByPatient_IdAndDepartment_IdAndTypeAndStatusIn(
                patient.getId(), department.getId(), AppointmentType.CONSULTATION, ACTIVE_STATUSES);

        if (hasActiveScheduledVisit) {
            log.warn("🟠 [CONFLICT] Patient ID: {} already has active scheduled visit in Dept ID: {}", patient.getId(), department.getId());
            throw new ConflictException("You already have an active scheduled appointment in the " + department.getName() + " department.");
        }

        if (req.getDoctorId() == null) throw new RuntimeException("doctorId is required");
        
        Doctor doctor = doctorRepository.findById(req.getDoctorId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));

        if (doctor.getDepartment() == null || !doctor.getDepartment().getId().equals(department.getId())) {
            log.error("Doctor ID: {} does not belong to Dept ID: {}", doctor.getId(), department.getId());
            throw new RuntimeException("This doctor does not belong to the selected department");
        }
        if (restrictToJuniorGrades && SCHEDULED_VISIT_GRADES.stream().noneMatch(g -> g == doctor.getGrade())) {
            log.warn("Attempted to book senior doctor ID: {}", doctor.getId());
            throw new RuntimeException("Only an INTERNE or RESIDENT doctor can be booked for a scheduled consultation");
        }

        if (req.getAppointmentDate() == null) throw new RuntimeException("appointmentDate is required");
        if (req.getAppointmentDate().isBefore(LocalDate.now())) throw new RuntimeException("Cannot book an appointment in the past");
        
        if (restrictToJuniorGrades && (req.getAppointmentDate().getDayOfWeek() == DayOfWeek.SATURDAY
                || req.getAppointmentDate().getDayOfWeek() == DayOfWeek.SUNDAY)) {
            throw new RuntimeException("The clinic is closed on weekends");
        }
        if (!restrictToJuniorGrades && req.getAppointmentDate().getDayOfWeek() == DayOfWeek.SUNDAY) {
            throw new RuntimeException("The clinic is closed on Sundays");
        }

        if (req.getAppointmentTime() == null) throw new RuntimeException("appointmentTime is required");
        if (restrictToJuniorGrades && !WORKING_SLOTS.contains(req.getAppointmentTime())) {
            throw new RuntimeException("appointmentTime must be one of the published working slots");
        }

        String reason = req.getReason() != null ? req.getReason().trim() : "";
        if (reason.isEmpty()) throw new RuntimeException("reason is required");

        if (appointmentRepository.existsByDoctor_IdAndAppointmentDateAndAppointmentTimeAndTypeAndStatusNot(
                doctor.getId(), req.getAppointmentDate(), req.getAppointmentTime(),
                AppointmentType.CONSULTATION, AppointmentStatus.CANCELLED)) {
            log.warn("🟠 [CONFLICT] Slot {} on {} for Doctor ID: {} is already taken.", req.getAppointmentTime(), req.getAppointmentDate(), doctor.getId());
            throw new ConflictException("This slot was just booked, please choose another one");
        }

        log.info("🔵 All validations passed. Saving appointment...");
        Appointment appointment = new Appointment();
        appointment.setPatient(patient);
        appointment.setDepartment(department);
        appointment.setDoctor(doctor);
        appointment.setAppointmentDate(req.getAppointmentDate());
        appointment.setAppointmentTime(req.getAppointmentTime());
        appointment.setIsReserveSlot(false);
        appointment.setType(AppointmentType.CONSULTATION);
        appointment.setVisitReason(reason);
        appointment.setEnteredSymptoms(reason);
        appointment.setStatus(AppointmentStatus.CONFIRMED);
        appointment.setCreatedAt(java.time.LocalDateTime.now());
        appointment.setSubmittedAt(java.time.LocalDateTime.now());
        appointment.setEmergencyEnRoute(false);
        appointment.setCurrentStage(ma.ensi.hmc.modules.appointments.model.AppointmentStage.WAITING);

        try {
            appointment = appointmentRepository.saveAndFlush(appointment);
            log.info("✅ Appointment successfully saved. ID: {}", appointment.getId());
        } catch (DataIntegrityViolationException e) {
            log.error("🔴 DB Integrity Violation: Slot already taken.");
            throw new ConflictException("This slot was just booked, please choose another one");
        }

        log.info("Dispatching notification to patient ID: {}", patient.getId());
        String notificationMessage = String.format(
                "Your appointment with Dr. %s %s (%s) on %s at %s has been confirmed.",
                doctor.getFirstName(), doctor.getLastName(), department.getName(),
                appointment.getAppointmentDate(), appointment.getAppointmentTime());
        notificationManager.dispatchNotification(patient, "Appointment confirmed", notificationMessage, "SUCCESS");

        return mapToDTO(appointment);
    }

    public List<AppointmentResponseDTO> getMyAppointments(String patientEmail) {
        log.info("Fetching appointments for patient: {}", patientEmail);
        Patient patient = getPatientByEmail(patientEmail);
        return appointmentRepository.findByPatient_IdOrderByAppointmentDateDescAppointmentTimeDesc(patient.getId()).stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    public AppointmentResponseDTO getAppointmentById(Long id, String patientEmail) {
        log.info("Fetching appointment ID: {} for patient: {}", id, patientEmail);
        Patient patient = getPatientByEmail(patientEmail);
        Appointment appointment = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
        if (!appointment.getPatient().getId().equals(patient.getId())) {
            log.warn("Security Alert: Patient {} tried to access Appointment {}", patient.getId(), id);
            throw new ResourceNotFoundException("Appointment not found");
        }
        return mapToDTO(appointment);
    }

    public AppointmentResponseDTO getNextAppointment(String patientEmail) {
        Patient patient = getPatientByEmail(patientEmail);
        LocalDate today = LocalDate.now();
        LocalTime now = LocalTime.now();

        return appointmentRepository
                .findByPatient_IdAndAppointmentDateGreaterThanEqualAndStatusNotOrderByAppointmentDateAscAppointmentTimeAsc(
                        patient.getId(), today, AppointmentStatus.CANCELLED)
                .stream()
                .filter(a -> !a.getAppointmentDate().isEqual(today)
                        || a.getAppointmentTime() == null
                        || !a.getAppointmentTime().isBefore(now))
                .findFirst()
                .map(this::mapToDTO)
                .orElse(null);
    }

    public List<AppointmentResponseDTO> getRecentAppointments(String patientEmail, int limit) {
        Patient patient = getPatientByEmail(patientEmail);
        return appointmentRepository.findByPatient_IdOrderByAppointmentDateDescAppointmentTimeDesc(patient.getId()).stream()
                .limit(limit)
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    public List<MonthlyVisitDTO> getVisitsLast12Months(String patientEmail) {
        Patient patient = getPatientByEmail(patientEmail);
        LocalDate today = LocalDate.now();
        LocalDate start = today.minusMonths(11).withDayOfMonth(1);

        Map<YearMonth, Long> counts = appointmentRepository
                .findByPatient_IdAndAppointmentDateBetweenAndStatusNot(patient.getId(), start, today, AppointmentStatus.CANCELLED)
                .stream()
                .collect(Collectors.groupingBy(a -> YearMonth.from(a.getAppointmentDate()), Collectors.counting()));

        List<MonthlyVisitDTO> result = new ArrayList<>();
        YearMonth cursor = YearMonth.from(start);
        YearMonth end = YearMonth.from(today);
        while (!cursor.isAfter(end)) {
            result.add(MonthlyVisitDTO.builder()
                    .month(cursor.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH))
                    .count(counts.getOrDefault(cursor, 0L).intValue())
                    .build());
            cursor = cursor.plusMonths(1);
        }
        return result;
    }

    public List<AvailableDoctorDTO> getAllDoctorsForReception(Long departmentId) {
        log.info("Fetching all doctors for reception filter Dept: {}", departmentId);
        List<Doctor> doctors = departmentId != null
                ? doctorRepository.findByDepartment_Id(departmentId)
                : doctorRepository.findAll();

        return doctors.stream()
                .map(d -> AvailableDoctorDTO.builder()
                        .id(d.getId())
                        .firstName(d.getFirstName())
                        .lastName(d.getLastName())
                        .specialty(d.getSpecialty())
                        .grade(d.getGrade() != null ? d.getGrade().getLabel() : null)
                        .departmentId(d.getDepartment() != null ? d.getDepartment().getId() : null)
                        .departmentName(d.getDepartment() != null ? d.getDepartment().getName() : null)
                        .build())
                .collect(Collectors.toList());
    }

    public List<AppointmentResponseDTO> getSchedule(LocalDate start, LocalDate end, Long doctorId, Long departmentId) {
        if (start == null || end == null) throw new RuntimeException("start and end are required");
        if (end.isBefore(start)) throw new RuntimeException("end must not be before start");

        return appointmentRepository.findByAppointmentDateBetweenOrderByAppointmentDateAscAppointmentTimeAsc(start, end).stream()
                .filter(a -> doctorId == null || (a.getDoctor() != null && a.getDoctor().getId().equals(doctorId)))
                .filter(a -> departmentId == null || a.getDepartment().getId().equals(departmentId))
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    public AppointmentResponseDTO getAppointmentByIdForReception(Long id) {
        Appointment appointment = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
        return mapToDTO(appointment);
    }

    private Patient getPatientByEmail(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return patientRepository.findById(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found"));
    }

    private AppointmentResponseDTO mapToDTO(Appointment a) {
        return AppointmentResponseDTO.builder()
                .id(a.getId())
                .reference("APT-" + a.getId())
                .patientId(a.getPatient() != null ? a.getPatient().getId() : null)
                .patientName(a.getPatient() != null ? a.getPatient().getFirstName() + " " + a.getPatient().getLastName() : null)
                .departmentId(a.getDepartment().getId())
                .departmentName(a.getDepartment().getName())
                .doctorId(a.getDoctor() != null ? a.getDoctor().getId() : null)
                .doctorName(a.getDoctor() != null ? a.getDoctor().getFirstName() + " " + a.getDoctor().getLastName() : null)
                .doctorGrade(a.getDoctor() != null && a.getDoctor().getGrade() != null ? a.getDoctor().getGrade().getLabel() : null)
                .appointmentDate(a.getAppointmentDate())
                .appointmentTime(a.getAppointmentTime())
                .type(a.getType() != null ? a.getType().name() : null)
                .reason(a.getVisitReason())
                .status(a.getStatus() != null ? a.getStatus().name() : null)
                .currentStage(a.getCurrentStage() != null ? a.getCurrentStage().name() : null) // ✅ Fixed here using .name()
                .emergencyEnRoute(a.getEmergencyEnRoute())
                .bedId(a.getBed() == null ? null : a.getBed().getId())
                .bedCode(a.getBed() == null ? null : a.getBed().getBedCode())
                .createdAt(a.getCreatedAt())
                .build();
    }

    @Transactional
    public AppointmentResponseDTO createUrgentAppointment(
            String patientEmail,
            Long departmentId,
            String enteredSymptoms,
            String visitReason,
            boolean emergencyEnRoute,
            List<MultipartFile> files) {
        
        log.info("🟢 [START] Creating URGENT appointment for Patient Email: {}", patientEmail);
        Patient patient = getPatientByEmail(patientEmail);
        Department department = departmentRepository.findById(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));

        boolean hasActiveUrgentVisit = appointmentRepository.existsByPatient_IdAndDepartment_IdAndTypeAndStatusIn(
                patient.getId(), department.getId(), AppointmentType.CONSULTATION, ACTIVE_STATUSES);

        if (hasActiveUrgentVisit) {
            log.warn("🟠 [CONFLICT] Patient {} already has an active urgent visit in Dept {}", patient.getId(), department.getId());
            throw new ConflictException("You already have an active urgent request in the " + department.getName() + " department.");
        }

        Appointment appointment = new Appointment();
        appointment.setPatient(patient);
        appointment.setDepartment(department);
        appointment.setVisitReason(visitReason);
        appointment.setEnteredSymptoms(enteredSymptoms);
        appointment.setStatus(AppointmentStatus.TRIAGE_PENDING);
        appointment.setType(AppointmentType.CONSULTATION);
        appointment.setEmergencyEnRoute(emergencyEnRoute);
        
        SlotDateTime availableSlot = findNextAvailableUrgentSlot(department.getId());
        appointment.setAppointmentDate(availableSlot.date);
        appointment.setAppointmentTime(availableSlot.time);
        
        appointment.setCreatedAt(java.time.LocalDateTime.now());
        appointment.setSubmittedAt(java.time.LocalDateTime.now());

        log.info("🔵 Saving urgent appointment to DB (Assigned Slot: {} at {})...", availableSlot.date, availableSlot.time);
        Appointment saved = appointmentRepository.save(appointment);
        log.info("✅ Urgent appointment saved. ID: {}", saved.getId());

        List<User> staffUsers = userRepository.findAll().stream()
                .filter(u -> u.getRole() != null && (
                        u.getRole().name().equals("RECEPTIONIST") || 
                        u.getRole().name().equals("ADMIN") || 
                        u.getRole().name().equals("MEDICAL_STAFF")))
                .collect(Collectors.toList());

        DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm");
        String formattedTime = saved.getAppointmentTime() != null ? saved.getAppointmentTime().format(timeFormatter) : "09:00";

        log.info("Dispatching alert notifications to {} staff members...", staffUsers.size());
        for (User staff : staffUsers) {
            String staffNotificationMessage = String.format(
                "🚨 URGENT CARE ALERT [Ref: APT-%d]\n👤 Patient: %s %s\n🏢 Department: %s\n💬 Reason: %s\n📅 Scheduled For: %s at %s\n🚗 Emergency En-Route: %s",
                saved.getId(),
                patient.getFirstName(),
                patient.getLastName(),
                department.getName(),
                visitReason,
                saved.getAppointmentDate(),
                formattedTime,
                emergencyEnRoute ? "YES" : "NO"
            );
            notificationManager.dispatchNotification(staff, "Urgent Care Triage", staffNotificationMessage, "CRITICAL");
        }

        return mapToDTO(saved);
    }
}