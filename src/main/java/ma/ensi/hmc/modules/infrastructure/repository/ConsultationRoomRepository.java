package ma.ensi.hmc.modules.infrastructure.repository;

import ma.ensi.hmc.modules.infrastructure.model.ConsultationRoom;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ConsultationRoomRepository extends JpaRepository<ConsultationRoom, Long> {
    boolean existsByRoomCode(String roomCode);
}
