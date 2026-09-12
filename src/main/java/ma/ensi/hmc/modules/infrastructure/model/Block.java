package ma.ensi.hmc.modules.infrastructure.model;

import jakarta.persistence.*;
import lombok.*;
import ma.ensi.hmc.modules.departments.model.Department;

@Entity
@Table(name = "blocks")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
public class Block {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    private String name;

    private Integer transitCapacity;

    private Integer currentTransitCount;

    private String status;
}
