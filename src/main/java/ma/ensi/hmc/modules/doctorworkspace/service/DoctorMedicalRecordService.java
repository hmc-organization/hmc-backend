package ma.ensi.hmc.modules.doctorworkspace.service;

import ma.ensi.hmc.core.exception.ResourceNotFoundException;
import ma.ensi.hmc.modules.appointments.model.Appointment;
import ma.ensi.hmc.modules.appointments.repository.AppointmentRepository;
import ma.ensi.hmc.modules.doctorworkspace.dto.*;
import ma.ensi.hmc.modules.doctorworkspace.model.MedicalRecord;
import ma.ensi.hmc.modules.doctorworkspace.repository.MedicalRecordRepository;
import ma.ensi.hmc.modules.doctorworkspace.repository.PatientAllergyRepository;
import ma.ensi.hmc.modules.doctorworkspace.repository.PatientDocumentRepository;
import ma.ensi.hmc.modules.prescriptions.dto.PrescriptionResponseDTO;
import ma.ensi.hmc.modules.prescriptions.model.Prescription;
import ma.ensi.hmc.modules.prescriptions.repository.PrescriptionRepository;
import ma.ensi.hmc.modules.users.model.Doctor;
import ma.ensi.hmc.modules.users.model.Patient;
import ma.ensi.hmc.modules.users.model.User;
import ma.ensi.hmc.modules.users.repository.DoctorRepository;
import ma.ensi.hmc.modules.users.repository.PatientRepository;
import ma.ensi.hmc.modules.users.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class DoctorMedicalRecordService {

    private final AppointmentRepository appointmentRepository;
    private final PatientAllergyRepository patientAllergyRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final PatientDocumentRepository patientDocumentRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final UserRepository userRepository;

    public DoctorMedicalRecordService(AppointmentRepository appointmentRepository,
                                       PatientAllergyRepository patientAllergyRepository,
                                       MedicalRecordRepository medicalRecordRepository,
                                       PatientDocumentRepository patientDocumentRepository,
                                       PrescriptionRepository prescriptionRepository,
                                       PatientRepository patientRepository,
                                       DoctorRepository doctorRepository,
                                       UserRepository userRepository) {
        this.appointmentRepository = appointmentRepository;
        this.patientAllergyRepository = patientAllergyRepository;
        this.medicalRecordRepository = medicalRecordRepository;
        this.patientDocumentRepository = patientDocumentRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.userRepository = userRepository;
    }

    public MedicalRecordFullDTO getMedicalRecord(String doctorEmail, Long patientId) {
        Doctor doctor = getDoctorByEmail(doctorEmail);
        appointmentRepository.findTop1ByDoctor_IdAndPatient_IdOrderByAppointmentDateDescAppointmentTimeDesc(doctor.getId(), patientId)
                .orElseThrow(() -> new AccessDeniedException("This patient is not under your care"));

        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));

        List<AllergyDTO> allergies = patientAllergyRepository.findByPatient_Id(patientId).stream()
                .map(pa -> AllergyDTO.builder()
                        .id(pa.getAllergy().getId())
                        .name(pa.getAllergy().getName())
                        .severity(pa.getSeverity())
                        .build())
                .collect(Collectors.toList());

        MedicalRecord record = medicalRecordRepository.findByPatient_Id(patientId).orElse(null);
        VitalsDTO vitals = record != null ? mapToVitalsDTO(record) : VitalsDTO.builder().build();
        String clinicalNotes = record != null ? record.getClinicalNotes() : null;

        List<VisitHistoryItemDTO> visitHistory = appointmentRepository
                .findByPatient_IdOrderByAppointmentDateDescAppointmentTimeDesc(patientId).stream()
                .map(this::mapToVisitHistoryItem)
                .collect(Collectors.toList());

        List<PrescriptionResponseDTO> prescriptions = prescriptionRepository
                .findByPatient_IdOrderByCreatedAtDesc(patientId).stream()
                .map(this::mapToPrescriptionDTO)
                .collect(Collectors.toList());

        List<DocumentDTO> documents = patientDocumentRepository.findByPatient_IdOrderByUploadedAtDesc(patientId).stream()
                .map(d -> DocumentDTO.builder()
                        .id(d.getId())
                        .fileName(d.getFileName())
                        .fileUrl(d.getFileUrl())
                        .fileType(d.getFileType())
                        .uploadedByDoctorName(d.getUploadedByDoctor() != null
                                ? d.getUploadedByDoctor().getFirstName() + " " + d.getUploadedByDoctor().getLastName() : null)
                        .uploadedAt(d.getUploadedAt())
                        .build())
                .collect(Collectors.toList());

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

        return MedicalRecordFullDTO.builder()
                .patient(patientDTO)
                .allergies(allergies)
                .vitals(vitals)
                .clinicalNotes(clinicalNotes)
                .visitHistory(visitHistory)
                .prescriptions(prescriptions)
                .documents(documents)
                .build();
    }

    private VisitHistoryItemDTO mapToVisitHistoryItem(Appointment a) {
        return VisitHistoryItemDTO.builder()
                .appointmentId(a.getId())
                .date(a.getAppointmentDate())
                .time(a.getAppointmentTime())
                .reason(a.getVisitReason())
                .doctorName(a.getDoctor() != null ? a.getDoctor().getFirstName() + " " + a.getDoctor().getLastName() : null)
                .type(a.getType() != null ? a.getType().name() : null)
                .status(a.getStatus() != null ? a.getStatus().name() : null)
                .build();
    }

    private PrescriptionResponseDTO mapToPrescriptionDTO(Prescription p) {
        return PrescriptionResponseDTO.builder()
                .id(p.getId())
                .patientId(p.getPatient().getId())
                .patientName(p.getPatient().getFirstName() + " " + p.getPatient().getLastName())
                .patientCin(p.getPatient().getCin())
                .medication(p.getMedication())
                .dosage(p.getDosage())
                .duration(p.getDuration())
                .instructions(p.getInstructions())
                .prescribedBy(p.getDoctor().getFirstName() + " " + p.getDoctor().getLastName())
                .prescribedByGrade(p.getDoctor().getGrade() != null ? p.getDoctor().getGrade().getLabel() : null)
                .status(p.getStatus() != null ? p.getStatus().name() : null)
                .createdAt(p.getCreatedAt())
                .build();
    }

    private VitalsDTO mapToVitalsDTO(MedicalRecord record) {
        return VitalsDTO.builder()
                .bloodPressure(record.getBloodPressure())
                .heartRate(record.getHeartRate())
                .temperature(record.getTemperature() != null ? record.getTemperature().doubleValue() : null)
                .weight(record.getWeight() != null ? record.getWeight().doubleValue() : null)
                .height(record.getHeight() != null ? record.getHeight().doubleValue() : null)
                .spo2(record.getSpo2())
                .bmi(record.getBmi() != null ? record.getBmi().doubleValue() : null)
                .build();
    }

    private Doctor getDoctorByEmail(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return doctorRepository.findById(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor profile not found"));
    }
}
