package ma.ensi.hmc.modules.doctorworkspace.model;

import jakarta.persistence.*;
import lombok.*;
import ma.ensi.hmc.modules.users.model.Doctor;
import ma.ensi.hmc.modules.users.model.Patient;

import java.time.LocalDateTime;

@Entity
@Table(name = "patient_documents")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
public class PatientDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @ManyToOne
    @JoinColumn(name = "uploaded_by_doctor_id")
    private Doctor uploadedByDoctor;

    @Column(name = "file_name", nullable = false)
    private String fileName;

    @Column(name = "file_url", nullable = false)
    private String fileUrl;

    @Column(name = "file_type")
    private String fileType;

    @Column(name = "cloudinary_public_id")
    private String cloudinaryPublicId;

    @Column(name = "cloudinary_resource_type")
    private String cloudinaryResourceType;

    @Column(name = "uploaded_at")
    private LocalDateTime uploadedAt;
}
