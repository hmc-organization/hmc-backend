package ma.ensi.hmc.modules.patients.service;

import lombok.RequiredArgsConstructor;
import ma.ensi.hmc.core.exception.ResourceNotFoundException;
import ma.ensi.hmc.modules.appointments.dto.AppointmentResponseDTO;
import ma.ensi.hmc.modules.appointments.dto.MonthlyVisitDTO;
import ma.ensi.hmc.modules.appointments.service.AppointmentService;
import ma.ensi.hmc.modules.notifications.model.NotificationPreference;
import ma.ensi.hmc.modules.notifications.repository.NotificationPreferenceRepository;
import ma.ensi.hmc.modules.patients.dto.PatientOverviewDTO;
import ma.ensi.hmc.modules.patients.dto.PatientProfileDTO;
import ma.ensi.hmc.modules.patients.dto.PatientRegistrationRequest;
import ma.ensi.hmc.modules.users.dto.UserDTO;
import ma.ensi.hmc.modules.users.model.Gender;
import ma.ensi.hmc.modules.users.model.Patient;
import ma.ensi.hmc.modules.users.model.Role;
import ma.ensi.hmc.modules.users.model.Status;
import ma.ensi.hmc.modules.users.model.User;
import ma.ensi.hmc.modules.users.repository.PatientRepository;
import ma.ensi.hmc.modules.users.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PatientService {

    private static final int RECENT_ACTIVITY_LIMIT = 5;

    private final AppointmentService appointmentService;
    private final PatientRepository patientRepository;
    private final UserRepository userRepository;
    private final NotificationPreferenceRepository notificationPreferenceRepository;
    private final PasswordEncoder passwordEncoder;

    // ==========================================
    // 1. OVERVIEW LOGIC (For Patient Role)
    // ==========================================
    public PatientOverviewDTO getOverview(String patientEmail) {
        User user = userRepository.findByEmail(patientEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Patient patient = patientRepository.findById(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found"));

        PatientProfileDTO profile = mapProfile(patient);
        AppointmentResponseDTO nextAppointment = appointmentService.getNextAppointment(patientEmail);
        List<MonthlyVisitDTO> visitsLast12Months = appointmentService.getVisitsLast12Months(patientEmail);
        int totalVisits = visitsLast12Months.stream().mapToInt(MonthlyVisitDTO::getCount).sum();
        List<AppointmentResponseDTO> recentActivity = appointmentService.getRecentAppointments(patientEmail, RECENT_ACTIVITY_LIMIT);

        return PatientOverviewDTO.builder()
                .profile(profile)
                .nextAppointment(nextAppointment)
                .visitsLast12Months(visitsLast12Months)
                .totalVisits(totalVisits)
                .recentActivity(recentActivity)
                .build();
    }

    private PatientProfileDTO mapProfile(Patient patient) {
        Integer age = patient.getDateOfBirth() != null
                ? Period.between(patient.getDateOfBirth(), LocalDate.now()).getYears()
                : null;

        return PatientProfileDTO.builder()
                .id(patient.getId())
                .firstName(patient.getFirstName())
                .lastName(patient.getLastName())
                .email(patient.getEmail())
                .phone(patient.getPhone())
                .cin(patient.getCin())
                .dateOfBirth(patient.getDateOfBirth())
                .age(age)
                .gender(patient.getGender() != null ? patient.getGender().name() : null)
                .address(patient.getAddress())
                .profileImageUrl(patient.getProfileImageUrl())
                .build();
    }

    // ==========================================
    // 2. MANAGEMENT LOGIC (For Receptionist)
    // ==========================================
    public Page<UserDTO> getAllPatients(String search, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").descending());
        Page<ma.ensi.hmc.modules.users.model.User> users;
        
        if (search != null && !search.trim().isEmpty()) {
            users = userRepository.searchByRole(search, Role.PATIENT, pageable);
        } else {
            users = userRepository.findByRole(Role.PATIENT, pageable);
        }
        return users.map(this::mapPatientToDTO);
    }

    @Transactional
    public UserDTO createPatient(PatientRegistrationRequest dto) {
        String phone = dto.getPhone().trim();
        if (userRepository.existsByPhone(phone)) {
            throw new RuntimeException("Phone number already exists!");
        }

        String email = dto.getEmail() == null || dto.getEmail().trim().isEmpty() ? null : dto.getEmail().trim();
        if (email != null && userRepository.existsByEmail(email)) {
            throw new RuntimeException("Email already exists!");
        }
        
        if (dto.getCin() != null && !dto.getCin().trim().isEmpty() && patientRepository.existsByCin(dto.getCin().trim().toUpperCase())) {
            throw new RuntimeException("CIN already exists!");
        }

        Patient patient = new Patient();
        patient.setFirstName(dto.getFirstName().trim());
        patient.setLastName(dto.getLastName().trim());
        patient.setPhone(phone);
        patient.setEmail(email);
        patient.setRole(Role.PATIENT);
        patient.setStatus(Status.ACTIVE);
        patient.setPassword(passwordEncoder.encode(UUID.randomUUID().toString())); // Default random password
        patient.setCin(dto.getCin() == null || dto.getCin().trim().isEmpty() ? null : dto.getCin().trim().toUpperCase());
        patient.setDateOfBirth(dto.getDateOfBirth());
        patient.setGender(dto.getGender() == null || dto.getGender().trim().isEmpty() ? null : Gender.valueOf(dto.getGender().toUpperCase()));
        patient.setAddress(dto.getAddress() == null || dto.getAddress().trim().isEmpty() ? null : dto.getAddress().trim());

        ma.ensi.hmc.modules.users.model.User savedPatient = userRepository.saveAndFlush(patient);
        
        NotificationPreference defaultPrefs = NotificationPreference.builder()
                .userId(savedPatient.getId()) 
                .inAppEnabled(true)
                .smsEnabled(true)
                .emailEnabled(false)
                .whatsappEnabled(false)
                .build();
                
        notificationPreferenceRepository.save(defaultPrefs);
        
        return mapPatientToDTO((Patient) savedPatient);
    }

    @Transactional
    public UserDTO updatePatient(Long id, PatientRegistrationRequest dto) {
        Patient patient = patientRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Patient not found"));

        if (dto.getEmail() != null && !dto.getEmail().trim().isEmpty()
                && !dto.getEmail().trim().equals(patient.getEmail())
                && userRepository.existsByEmail(dto.getEmail().trim())) {
            throw new RuntimeException("Email already exists!");
        }
        
        if (!dto.getPhone().trim().equals(patient.getPhone()) && userRepository.existsByPhone(dto.getPhone().trim())) {
            throw new RuntimeException("Phone number already exists!");
        }
        
        if (!dto.getCin().trim().equalsIgnoreCase(patient.getCin()) && patientRepository.existsByCin(dto.getCin().trim().toUpperCase())) {
            throw new RuntimeException("CIN already exists!");
        }

        patient.setFirstName(dto.getFirstName().trim());
        patient.setLastName(dto.getLastName().trim());
        patient.setPhone(dto.getPhone().trim());
        patient.setEmail(dto.getEmail() == null || dto.getEmail().trim().isEmpty() ? null : dto.getEmail().trim());
        patient.setCin(dto.getCin().trim().toUpperCase());
        patient.setDateOfBirth(dto.getDateOfBirth());
        patient.setGender(dto.getGender() == null || dto.getGender().trim().isEmpty() ? null : Gender.valueOf(dto.getGender().toUpperCase()));
        patient.setAddress(dto.getAddress() == null || dto.getAddress().trim().isEmpty() ? null : dto.getAddress().trim());
        
        return mapPatientToDTO((Patient) userRepository.save(patient));
    }

    private UserDTO mapPatientToDTO(ma.ensi.hmc.modules.users.model.User user) {
        Patient patient = (Patient) user;
        return UserDTO.builder()
                .id(patient.getId())
                .firstName(patient.getFirstName())
                .lastName(patient.getLastName())
                .email(patient.getEmail())
                .phone(patient.getPhone())
                .role(patient.getRole().toString())
                .status(patient.getStatus().toString())
                .profileImageUrl(patient.getProfileImageUrl())
                .is2FaEnabled(patient.getIs2faEnabled() != null && patient.getIs2faEnabled())
                .lastAccess("Just now")
                .cin(patient.getCin())
                .dateOfBirth(patient.getDateOfBirth())
                .gender(patient.getGender() != null ? patient.getGender().toString() : null)
                .address(patient.getAddress())
                .specialty("—") 
                .build();
    }
}