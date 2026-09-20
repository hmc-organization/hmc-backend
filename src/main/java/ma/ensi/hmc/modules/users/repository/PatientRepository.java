package ma.ensi.hmc.modules.users.repository;

import ma.ensi.hmc.modules.users.model.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;

@Repository
public interface PatientRepository extends JpaRepository<Patient, Long> {
    Optional<Patient> findByCin(String cin);
    boolean existsByCin(String cin);

    @Modifying
    @Query(value = "INSERT INTO patients (id, cin, date_of_birth, gender) VALUES (:id, :cin, :dob, :gender)", nativeQuery = true)
    void insertPatientProfile(@Param("id") Long id, @Param("cin") String cin, @Param("dob") LocalDate dob, @Param("gender") String gender);
}