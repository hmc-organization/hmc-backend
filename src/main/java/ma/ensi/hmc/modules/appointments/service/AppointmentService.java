package ma.ensi.hmc.modules.appointments.service;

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

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AppointmentService {

    private static final List<DoctorGrade> SCHEDULED_VISIT_GRADES = List.of(DoctorGrade.INTERNE, DoctorGrade.RESIDENT);

    private static final List<LocalTime> WORKING_SLOTS = List.of(
            LocalTime.of(9, 0), LocalTime.of(9, 30), LocalTime.of(10, 0), LocalTime.of(10, 30),
            LocalTime.of(11, 0), LocalTime.of(11, 30),
            LocalTime.of(14, 0), LocalTime.of(14, 30), LocalTime.of(15, 0), LocalTime.of(15, 30),
            LocalTime.of(16, 0), LocalTime.of(16, 30)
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

    public List<AvailableDepartmentDTO> getAvailableDepartments() {
        return departmentRepository.findByStatusOrderByNameAsc(DepartmentStatus.ACTIVE).stream()
                .map(d -> AvailableDepartmentDTO.builder()
                        .id(d.getId())
                        .name(d.getName())
                        .build())
                .collect(Collectors.toList());
    }

    public List<AvailableDoctorDTO> getAvailableDoctors(Long departmentId) {
        if (departmentId == null) {
            throw new RuntimeException("departmentId is required");
        }
        ma.ensi.hmc.modules.departments.model.Department department = departmentRepository.findById(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));
        if (department.getStatus() != DepartmentStatus.ACTIVE) {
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

    public List<AvailableSlotDTO> getAvailableSlots(Long doctorId, LocalDate date) {
        return getAvailableSlots(doctorId, date, true);
    }

    public List<AvailableSlotDTO> getAvailableSlots(Long doctorId, LocalDate date, boolean restrictToJuniorGrades) {
        if (doctorId == null || date == null) {
            throw new RuntimeException("doctorId and date are required");
        }
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));
        if (restrictToJuniorGrades && SCHEDULED_VISIT_GRADES.stream().noneMatch(g -> g == doctor.getGrade())) {
            throw new RuntimeException("This doctor is not available for scheduled consultations");
        }
        if (date.isBefore(LocalDate.now())) {
            throw new RuntimeException("Cannot fetch slots for a past date");
        }

        boolean closed = restrictToJuniorGrades
                ? (date.getDayOfWeek() == DayOfWeek.SATURDAY || date.getDayOfWeek() == DayOfWeek.SUNDAY)
                : date.getDayOfWeek() == DayOfWeek.SUNDAY;
        if (closed) {
            return List.of();
        }

        Set<LocalTime> bookedTimes = appointmentRepository
                .findByDoctor_IdAndAppointmentDateAndTypeAndStatusNot(doctorId, date, AppointmentType.CONSULTATION, AppointmentStatus.CANCELLED)
                .stream()
                .map(Appointment::getAppointmentTime)
                .collect(Collectors.toSet());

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
        Patient patient = getPatientByEmail(patientEmail);
        return createAppointmentInternal(patient, req, true);
    }

    @Transactional
    public AppointmentResponseDTO createAppointmentForPatient(AppointmentCreateRequest req) {
        if (req.getPatientId() == null) {
            throw new RuntimeException("patientId is required");
        }
        Patient patient = patientRepository.findById(req.getPatientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));
        return createAppointmentInternal(patient, req, false);
    }

    private AppointmentResponseDTO createAppointmentInternal(Patient patient, AppointmentCreateRequest req, boolean restrictToJuniorGrades) {
        if (req.getDepartmentId() == null) {
            throw new RuntimeException("departmentId is required");
        }
        Department department = departmentRepository.findById(req.getDepartmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));
        if (department.getStatus() != DepartmentStatus.ACTIVE) {
            throw new RuntimeException("This department is not open for scheduled consultations");
        }

        if (req.getDoctorId() == null) {
            throw new RuntimeException("doctorId is required");
        }
        Doctor doctor = doctorRepository.findById(req.getDoctorId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));

        if (doctor.getDepartment() == null || !doctor.getDepartment().getId().equals(department.getId())) {
            throw new RuntimeException("This doctor does not belong to the selected department");
        }
        if (restrictToJuniorGrades && SCHEDULED_VISIT_GRADES.stream().noneMatch(g -> g == doctor.getGrade())) {
            throw new RuntimeException("Only an INTERNE or RESIDENT doctor can be booked for a scheduled consultation");
        }

        if (req.getAppointmentDate() == null) {
            throw new RuntimeException("appointmentDate is required");
        }
        if (req.getAppointmentDate().isBefore(LocalDate.now())) {
            throw new RuntimeException("Cannot book an appointment in the past");
        }
        if (restrictToJuniorGrades && (req.getAppointmentDate().getDayOfWeek() == DayOfWeek.SATURDAY
                || req.getAppointmentDate().getDayOfWeek() == DayOfWeek.SUNDAY)) {
            throw new RuntimeException("The clinic is closed on weekends");
        }
        if (!restrictToJuniorGrades && req.getAppointmentDate().getDayOfWeek() == DayOfWeek.SUNDAY) {
            throw new RuntimeException("The clinic is closed on Sundays");
        }

        if (req.getAppointmentTime() == null) {
            throw new RuntimeException("appointmentTime is required");
        }
        if (restrictToJuniorGrades && !WORKING_SLOTS.contains(req.getAppointmentTime())) {
            throw new RuntimeException("appointmentTime must be one of the published working slots");
        }

        String reason = req.getReason() != null ? req.getReason().trim() : "";
        if (reason.isEmpty()) {
            throw new RuntimeException("reason is required");
        }

        if (appointmentRepository.existsByDoctor_IdAndAppointmentDateAndAppointmentTimeAndTypeAndStatusNot(
                doctor.getId(), req.getAppointmentDate(), req.getAppointmentTime(),
                AppointmentType.CONSULTATION, AppointmentStatus.CANCELLED)) {
            throw new ConflictException("This slot was just booked, please choose another one");
        }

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

        try {
            appointment = appointmentRepository.saveAndFlush(appointment);
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("This slot was just booked, please choose another one");
        }

        String notificationMessage = String.format(
                "Your appointment with Dr. %s %s (%s) on %s at %s has been confirmed.",
                doctor.getFirstName(), doctor.getLastName(), department.getName(),
                appointment.getAppointmentDate(), appointment.getAppointmentTime());
        notificationManager.dispatchNotification(patient, "Appointment confirmed", notificationMessage, "SUCCESS");

        return mapToDTO(appointment);
    }

    public List<AppointmentResponseDTO> getMyAppointments(String patientEmail) {
        Patient patient = getPatientByEmail(patientEmail);
        return appointmentRepository.findByPatient_IdOrderByAppointmentDateDescAppointmentTimeDesc(patient.getId()).stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    public AppointmentResponseDTO getAppointmentById(Long id, String patientEmail) {
        Patient patient = getPatientByEmail(patientEmail);
        Appointment appointment = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
        if (!appointment.getPatient().getId().equals(patient.getId())) {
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
        if (start == null || end == null) {
            throw new RuntimeException("start and end are required");
        }
        if (end.isBefore(start)) {
            throw new RuntimeException("end must not be before start");
        }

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
                .createdAt(a.getCreatedAt())
                .build();
    }
}
