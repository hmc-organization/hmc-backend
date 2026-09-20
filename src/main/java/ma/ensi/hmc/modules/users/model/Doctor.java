package ma.ensi.hmc.modules.users.model;

import jakarta.persistence.*;
import lombok.*;
import ma.ensi.hmc.modules.departments.model.Department;

@Entity
@Table(name = "doctors")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
public class Doctor extends User {

    private String specialty;

    @Column(unique = true)
    private String licenseNumber;

    @ManyToOne
    @JoinColumn(name = "department_id")
    private Department department;

    @Enumerated(EnumType.STRING)
    @Column(name = "doctor_grade")
    private DoctorGrade grade;
}