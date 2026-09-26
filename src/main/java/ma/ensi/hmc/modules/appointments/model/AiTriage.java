package ma.ensi.hmc.modules.appointments.model;

import jakarta.persistence.*;
import lombok.*;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.LocalDateTime;

@Entity
@Table(name = "ai_triage")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class AiTriage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "appointment_id", nullable = false, unique = true)
    private Appointment appointment;

    @Column(name = "urgency_score", nullable = false)
    private Integer urgencyScore;

    @Column(name = "priority_level", nullable = false)
    private String priorityLevel; // "Critical", "Urgent", "Standard"
    
    @Column(name = "evaluation_date", insertable = false, updatable = false)
    private LocalDateTime evaluationDate;

    @Column(name = "triage_status", nullable = false)
    private String triageStatus = "PENDING";

    @Column(name = "model_name")
    private String modelName;

    @Column(name = "prompt_version")
    private String promptVersion;

    @Column(name = "extracted_context")
    private String extractedContext;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "raw_response", columnDefinition = "jsonb")
    private String rawResponse;

    @Column(name = "evaluated_by", nullable = false)
    private String evaluatedBy = "OLLAMA";
}
