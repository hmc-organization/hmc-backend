package ma.ensi.hmc.modules.doctorworkspace.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import ma.ensi.hmc.core.exception.ResourceNotFoundException;
import ma.ensi.hmc.modules.appointments.repository.AppointmentRepository;
import ma.ensi.hmc.modules.doctorworkspace.dto.DocumentDTO;
import ma.ensi.hmc.modules.doctorworkspace.model.PatientDocument;
import ma.ensi.hmc.modules.doctorworkspace.repository.PatientDocumentRepository;
import ma.ensi.hmc.modules.users.model.Doctor;
import ma.ensi.hmc.modules.users.model.Patient;
import ma.ensi.hmc.modules.users.model.User;
import ma.ensi.hmc.modules.users.repository.DoctorRepository;
import ma.ensi.hmc.modules.users.repository.PatientRepository;
import ma.ensi.hmc.modules.users.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class DoctorDocumentService {

    private final PatientDocumentRepository patientDocumentRepository;
    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final UserRepository userRepository;
    private final Cloudinary cloudinary;

    public DoctorDocumentService(PatientDocumentRepository patientDocumentRepository,
                                  AppointmentRepository appointmentRepository,
                                  PatientRepository patientRepository,
                                  DoctorRepository doctorRepository,
                                  UserRepository userRepository,
                                  Cloudinary cloudinary) {
        this.patientDocumentRepository = patientDocumentRepository;
        this.appointmentRepository = appointmentRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.userRepository = userRepository;
        this.cloudinary = cloudinary;
    }

    public List<DocumentDTO> listDocuments(String doctorEmail, Long patientId) {
        assertUnderCare(doctorEmail, patientId);
        return patientDocumentRepository.findByPatient_IdOrderByUploadedAtDesc(patientId).stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Transactional
    public DocumentDTO uploadDocument(String doctorEmail, Long patientId, MultipartFile file) throws IOException {
        Doctor doctor = getDoctorByEmail(doctorEmail);
        assertUnderCare(doctorEmail, patientId);
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));

        Map uploadResult = cloudinary.uploader().upload(file.getBytes(), ObjectUtils.asMap(
                "folder", "hmc-app/patient-documents",
                "resource_type", "auto"
        ));

        PatientDocument document = new PatientDocument();
        document.setPatient(patient);
        document.setUploadedByDoctor(doctor);
        document.setFileName(file.getOriginalFilename());
        document.setFileUrl(uploadResult.get("secure_url").toString());
        document.setFileType(resolveFileType(file.getContentType()));
        document.setCloudinaryPublicId(uploadResult.get("public_id").toString());
        document.setCloudinaryResourceType(uploadResult.get("resource_type").toString());
        document.setUploadedAt(LocalDateTime.now());

        return mapToDTO(patientDocumentRepository.save(document));
    }

    @Transactional
    public void deleteDocument(String doctorEmail, Long patientId, Long documentId) throws IOException {
        assertUnderCare(doctorEmail, patientId);
        PatientDocument document = patientDocumentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found"));
        if (!document.getPatient().getId().equals(patientId)) {
            throw new ResourceNotFoundException("Document not found");
        }
        if (document.getCloudinaryPublicId() != null) {
            cloudinary.uploader().destroy(document.getCloudinaryPublicId(),
                    ObjectUtils.asMap("resource_type", document.getCloudinaryResourceType()));
        }
        patientDocumentRepository.delete(document);
    }

    private String resolveFileType(String contentType) {
        if (contentType == null) return "OTHER";
        if (contentType.equals("application/pdf")) return "PDF";
        if (contentType.startsWith("image/")) return "IMG";
        return "OTHER";
    }

    private void assertUnderCare(String doctorEmail, Long patientId) {
        Doctor doctor = getDoctorByEmail(doctorEmail);
        appointmentRepository.findTop1ByDoctor_IdAndPatient_IdOrderByAppointmentDateDescAppointmentTimeDesc(doctor.getId(), patientId)
                .orElseThrow(() -> new AccessDeniedException("This patient is not under your care"));
    }

    private Doctor getDoctorByEmail(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return doctorRepository.findById(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor profile not found"));
    }

    private DocumentDTO mapToDTO(PatientDocument d) {
        return DocumentDTO.builder()
                .id(d.getId())
                .fileName(d.getFileName())
                .fileUrl(d.getFileUrl())
                .fileType(d.getFileType())
                .uploadedByDoctorName(d.getUploadedByDoctor() != null
                        ? d.getUploadedByDoctor().getFirstName() + " " + d.getUploadedByDoctor().getLastName() : null)
                .uploadedAt(d.getUploadedAt())
                .build();
    }
}
