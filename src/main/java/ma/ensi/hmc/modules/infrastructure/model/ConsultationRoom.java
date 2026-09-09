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

    @ManyToOne
    @JoinColumn(name = "block_id")
    private Block block;

    @Column(unique = true)
    private String roomCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "room_type")
    private RoomType roomType;

    @ManyToOne
    @JoinColumn(name = "head_doctor_id")
    private Doctor headDoctor;

    private String floor;

    private String status;

    private String notes;
}
