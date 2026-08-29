package ma.ensi.hmc.modules.users.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "doctors")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
public class Doctor extends User {

    private String specialty;

    @Column(unique = true)
    private String licenseNumber;
}