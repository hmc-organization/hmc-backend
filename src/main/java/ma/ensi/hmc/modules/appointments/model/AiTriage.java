package ma.ensi.hmc.modules.appointments.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "ai_triage")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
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

    @Column(name = "evaluation_date")
    private LocalDateTime evaluationDate;
}
