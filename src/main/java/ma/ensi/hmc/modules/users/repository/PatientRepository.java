package ma.ensi.hmc.modules.users.repository;

import ma.ensi.hmc.modules.users.model.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;

public interface PatientRepository extends JpaRepository<Patient, Long> {
    boolean existsByCin(String cin);

    @Modifying
    @Transactional
    @Query(value = "INSERT INTO patients (id, cin, date_of_birth, gender) VALUES (:id, :cin, :dob, :gender)", nativeQuery = true)
    void insertPatientProfile(Long id, String cin, LocalDate dob, String gender);
}