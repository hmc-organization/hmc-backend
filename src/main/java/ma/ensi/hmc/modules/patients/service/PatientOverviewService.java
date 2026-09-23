package ma.ensi.hmc.modules.patients.service;

import ma.ensi.hmc.core.exception.ResourceNotFoundException;
import ma.ensi.hmc.modules.appointments.dto.AppointmentResponseDTO;
import ma.ensi.hmc.modules.appointments.dto.MonthlyVisitDTO;
import ma.ensi.hmc.modules.appointments.service.AppointmentService;
import ma.ensi.hmc.modules.patients.dto.PatientOverviewDTO;
import ma.ensi.hmc.modules.patients.dto.PatientProfileDTO;
import ma.ensi.hmc.modules.users.model.Patient;
import ma.ensi.hmc.modules.users.model.User;
import ma.ensi.hmc.modules.users.repository.PatientRepository;
import ma.ensi.hmc.modules.users.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;

@Service
public class PatientOverviewService {

    private static final int RECENT_ACTIVITY_LIMIT = 5;

    private final AppointmentService appointmentService;
    private final PatientRepository patientRepository;
    private final UserRepository userRepository;

    public PatientOverviewService(AppointmentService appointmentService,
                                   PatientRepository patientRepository,
                                   UserRepository userRepository) {
        this.appointmentService = appointmentService;
        this.patientRepository = patientRepository;
        this.userRepository = userRepository;
    }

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
}
