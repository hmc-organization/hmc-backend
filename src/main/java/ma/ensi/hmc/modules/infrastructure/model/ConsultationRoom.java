package ma.ensi.hmc.modules.infrastructure.model;

import jakarta.persistence.*;
import lombok.*;
import ma.ensi.hmc.modules.departments.model.Department;
import ma.ensi.hmc.modules.users.model.Doctor;

@Entity
@Table(name = "consultation_rooms")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
public class ConsultationRoom {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @Column(name = "room_code", unique = true, updatable = false, nullable = false)
    private String roomCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "room_type", nullable = false, updatable = false)
    private RoomType roomType;

    private String name;

    private Integer capacite;

    @ManyToOne
    @JoinColumn(name = "head_doctor_id")
    private Doctor headDoctor;

    @Enumerated(EnumType.STRING)
    private RoomStatus status;

    private String notes;
}
