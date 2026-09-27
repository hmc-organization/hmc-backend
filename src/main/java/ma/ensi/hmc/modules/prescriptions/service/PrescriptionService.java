package ma.ensi.hmc.modules.prescriptions.service;

import ma.ensi.hmc.core.exception.ResourceNotFoundException;
import ma.ensi.hmc.modules.prescriptions.dto.PrescriptionCreateRequest;
import ma.ensi.hmc.modules.prescriptions.dto.PrescriptionResponseDTO;
import ma.ensi.hmc.modules.prescriptions.model.Prescription;
import ma.ensi.hmc.modules.prescriptions.model.PrescriptionStatus;
import ma.ensi.hmc.modules.prescriptions.repository.PrescriptionRepository;
import ma.ensi.hmc.modules.users.model.Doctor;
import ma.ensi.hmc.modules.users.model.Patient;
import ma.ensi.hmc.modules.users.model.User;
import ma.ensi.hmc.modules.users.repository.DoctorRepository;
import ma.ensi.hmc.modules.users.repository.PatientRepository;
import ma.ensi.hmc.modules.users.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class PrescriptionService {

    private final PrescriptionRepository prescriptionRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final UserRepository userRepository;

    public PrescriptionService(PrescriptionRepository prescriptionRepository,
                                PatientRepository patientRepository,
                                DoctorRepository doctorRepository,
                                UserRepository userRepository) {
        this.prescriptionRepository = prescriptionRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.userRepository = userRepository;
    }

    public PrescriptionResponseDTO createPrescription(String doctorEmail, PrescriptionCreateRequest request) {
        Doctor doctor = getDoctorByEmail(doctorEmail);
        Patient patient = patientRepository.findById(request.getPatientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));

        Prescription prescription = new Prescription();
        prescription.setPatient(patient);
        prescription.setDoctor(doctor);
        prescription.setMedication(request.getMedication());
        prescription.setDosage(request.getDosage());
        prescription.setDuration(request.getDuration());
        prescription.setInstructions(request.getInstructions());
        prescription.setStatus(PrescriptionStatus.ACTIVE);
        prescription.setCreatedAt(LocalDateTime.now());

        return mapToDTO(prescriptionRepository.save(prescription));
    }

    private Doctor getDoctorByEmail(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return doctorRepository.findById(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor profile not found"));
    }

    public List<PrescriptionResponseDTO> getMyPrescriptions(String patientEmail, String statusFilter) {
        Patient patient = getPatientByEmail(patientEmail);

        List<Prescription> prescriptions;
        if (statusFilter != null && !statusFilter.isBlank()) {
            PrescriptionStatus status;
            try {
                status = PrescriptionStatus.valueOf(statusFilter.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new RuntimeException("status must be ACTIVE, EXPIRED or CANCELLED");
            }
            prescriptions = prescriptionRepository.findByPatient_IdAndStatusOrderByCreatedAtDesc(patient.getId(), status);
        } else {
            prescriptions = prescriptionRepository.findByPatient_IdOrderByCreatedAtDesc(patient.getId());
        }

        return prescriptions.stream().map(this::mapToDTO).collect(Collectors.toList());
    }

    public PrescriptionResponseDTO getPrescriptionById(Long id, String patientEmail) {
        Prescription prescription = getOwnedPrescription(id, patientEmail);
        return mapToDTO(prescription);
    }

    public byte[] generatePrescriptionPdf(Long id, String patientEmail) {
        Prescription prescription = getOwnedPrescription(id, patientEmail);
        return PrescriptionPdfGenerator.generate(prescription);
    }

    private Prescription getOwnedPrescription(Long id, String patientEmail) {
        Patient patient = getPatientByEmail(patientEmail);
        Prescription prescription = prescriptionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Prescription not found"));
        if (!prescription.getPatient().getId().equals(patient.getId())) {
            throw new ResourceNotFoundException("Prescription not found");
        }
        return prescription;
    }

    public List<PrescriptionResponseDTO> getPrescriptionsByDoctor(String doctorEmail, String statusFilter, String search) {
        Doctor doctor = getDoctorByEmail(doctorEmail);

        List<Prescription> prescriptions;
        if (statusFilter != null && !statusFilter.isBlank()) {
            PrescriptionStatus status;
            try {
                status = PrescriptionStatus.valueOf(statusFilter.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new RuntimeException("status must be ACTIVE, EXPIRED or CANCELLED");
            }
            prescriptions = prescriptionRepository.findByDoctor_IdAndStatusOrderByCreatedAtDesc(doctor.getId(), status);
        } else {
            prescriptions = prescriptionRepository.findByDoctor_IdOrderByCreatedAtDesc(doctor.getId());
        }

        String needle = search != null ? search.trim().toLowerCase() : null;
        if (needle != null && !needle.isEmpty()) {
            prescriptions = prescriptions.stream()
                    .filter(p -> {
                        String patientName = (p.getPatient().getFirstName() + " " + p.getPatient().getLastName()).toLowerCase();
                        String cin = p.getPatient().getCin() != null ? p.getPatient().getCin().toLowerCase() : "";
                        return p.getMedication().toLowerCase().contains(needle)
                                || patientName.contains(needle)
                                || cin.contains(needle);
                    })
                    .collect(Collectors.toList());
        }

        return prescriptions.stream().map(this::mapToDTO).collect(Collectors.toList());
    }

    public byte[] generatePrescriptionPdfForDoctor(Long id, String doctorEmail) {
        Doctor doctor = getDoctorByEmail(doctorEmail);
        Prescription prescription = prescriptionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Prescription not found"));
        if (!prescription.getDoctor().getId().equals(doctor.getId())) {
            throw new ResourceNotFoundException("Prescription not found");
        }
        return PrescriptionPdfGenerator.generate(prescription);
    }

    private Patient getPatientByEmail(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return patientRepository.findById(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found"));
    }

    private PrescriptionResponseDTO mapToDTO(Prescription p) {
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
}
