package ma.ensi.hmc.modules.infrastructure.repository;

import ma.ensi.hmc.modules.infrastructure.model.ConsultationRoom;
import ma.ensi.hmc.modules.infrastructure.model.RoomType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ConsultationRoomRepository extends JpaRepository<ConsultationRoom, Long> {
    boolean existsByRoomCode(String roomCode);

    long countByDepartment_IdAndRoomType(Long departmentId, RoomType roomType);

    long countByRoomType(RoomType roomType);

    List<ConsultationRoom> findByDepartment_Id(Long departmentId);

    List<ConsultationRoom> findByDepartment_IdAndRoomType(Long departmentId, RoomType roomType);

    java.util.Optional<ConsultationRoom> findFirstByDepartment_IdAndName(Long departmentId, String name);

    @Query("SELECT r FROM ConsultationRoom r WHERE " +
            "(:departmentId IS NULL OR r.department.id = :departmentId) AND " +
            "(:type IS NULL OR r.roomType = :type)")
    List<ConsultationRoom> search(@Param("departmentId") Long departmentId, @Param("type") RoomType type);
}
