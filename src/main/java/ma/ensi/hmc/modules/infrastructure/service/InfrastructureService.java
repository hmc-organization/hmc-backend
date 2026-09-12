package ma.ensi.hmc.modules.infrastructure.service;

import lombok.RequiredArgsConstructor;
import ma.ensi.hmc.modules.departments.model.Department;
import ma.ensi.hmc.modules.infrastructure.model.Bed;
import ma.ensi.hmc.modules.infrastructure.model.Block;
import ma.ensi.hmc.modules.infrastructure.model.ConsultationRoom;
import ma.ensi.hmc.modules.infrastructure.model.RoomType;
import ma.ensi.hmc.modules.infrastructure.repository.BedRepository;
import ma.ensi.hmc.modules.infrastructure.repository.BlockRepository;
import ma.ensi.hmc.modules.infrastructure.repository.ConsultationRoomRepository;
import ma.ensi.hmc.modules.users.model.Doctor;
import ma.ensi.hmc.modules.users.model.DoctorGrade;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class InfrastructureService {

    private final BlockRepository blockRepository;
    private final ConsultationRoomRepository consultationRoomRepository;
    private final BedRepository bedRepository;

    @Transactional
    public void setupDepartmentInfrastructure(Department department, Map<DoctorGrade, Doctor> doctorsByGrade) {
        if (blockRepository.existsByDepartment_Id(department.getId())) {
            // Infrastructure was already created on a previous activation (e.g. department was
            // deactivated and re-activated) - don't recreate it and hit the room_code unique constraint.
            return;
        }

        String prefix = department.getName().substring(0, Math.min(4, department.getName().length())).toUpperCase();

        Block block = new Block();
        block.setDepartment(department);
        block.setName("Bloc Operatoire " + department.getName());
        block.setTransitCapacity(2);
        block.setCurrentTransitCount(0);
        block.setStatus("ACTIVE");
        blockRepository.save(block);

        createRoom(department, null, prefix + "-CONS-01", RoomType.CONSULTATION, doctorsByGrade.get(DoctorGrade.INTERNE));
        createRoom(department, null, prefix + "-CONS-02", RoomType.CONSULTATION, doctorsByGrade.get(DoctorGrade.RESIDENT));

        List<Doctor> urgencyHeads = List.of(
                doctorsByGrade.get(DoctorGrade.PROF_ASSISTANT),
                doctorsByGrade.get(DoctorGrade.PROF_AGREGE),
                doctorsByGrade.get(DoctorGrade.CHEF_DE_SERVICE)
        );

        for (int i = 1; i <= 4; i++) {
            Doctor head = i <= urgencyHeads.size() ? urgencyHeads.get(i - 1) : null;
            ConsultationRoom room = createRoom(department, block, prefix + "-URG-0" + i, RoomType.URGENCY, head);

            Bed bed = new Bed();
            bed.setRoom(room);
            bed.setBedCode(room.getRoomCode() + "-BED-01");
            bed.setStatus("AVAILABLE");
            bedRepository.save(bed);
        }
    }

    private ConsultationRoom createRoom(Department department, Block block, String roomCode, RoomType type, Doctor headDoctor) {
        ConsultationRoom room = new ConsultationRoom();
        room.setDepartment(department);
        room.setBlock(block);
        room.setRoomCode(roomCode);
        room.setRoomType(type);
        room.setHeadDoctor(headDoctor);
        room.setStatus("ACTIVE");
        return consultationRoomRepository.save(room);
    }
}
