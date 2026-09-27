package ma.ensi.hmc.modules.infrastructure.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "beds")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
public class Bed {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "room_id", nullable = false)
    private ConsultationRoom room;

    @Column(name = "bed_code")
    private String bedCode;

    @Enumerated(EnumType.STRING)
    private BedStatus status;
}
