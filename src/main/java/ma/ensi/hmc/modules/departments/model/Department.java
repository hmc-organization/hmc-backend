package ma.ensi.hmc.modules.departments.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "departments")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
public class Department {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;

    @Column(unique = true, length = 10)
    private String code;

    private String description;

    @Enumerated(EnumType.STRING)
    private DepartmentStatus status;
}
