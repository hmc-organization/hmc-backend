package ma.ensi.hmc.modules.infrastructure.service;

import lombok.RequiredArgsConstructor;
import ma.ensi.hmc.modules.departments.model.Department;
import ma.ensi.hmc.modules.infrastructure.dto.RoomCreateRequest;
import ma.ensi.hmc.modules.users.model.Doctor;
import ma.ensi.hmc.modules.users.model.DoctorGrade;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class InfrastructureService {

    private final RoomService roomService;

    @Transactional
    public void setupDepartmentInfrastructure(Department department, Map<DoctorGrade, Doctor> doctorsByGrade) {
        if (!roomService.getRooms(department.getId(), null).isEmpty()) {
            // Infrastructure was already created on a previous activation (e.g. department was
            // deactivated and re-activated) - don't recreate it and hit the room_code unique constraint.
            return;
        }

        roomService.createRoom(RoomCreateRequest.builder()
                .departmentId(department.getId())
                .roomType("CONSULTATION")
                .headDoctorId(doctorsByGrade.get(DoctorGrade.INTERNE).getId())
                .build());

        roomService.createRoom(RoomCreateRequest.builder()
                .departmentId(department.getId())
                .roomType("CONSULTATION")
                .headDoctorId(doctorsByGrade.get(DoctorGrade.RESIDENT).getId())
                .build());

        roomService.createRoom(RoomCreateRequest.builder()
                .departmentId(department.getId())
                .roomType("URGENCY")
                .name("Salle d'urgence")
                .capacite(2)
                .build());

        roomService.createRoom(RoomCreateRequest.builder()
                .departmentId(department.getId())
                .roomType("URGENCY")
                .name("Bloc Operatoire")
                .build());

        roomService.createRoom(RoomCreateRequest.builder()
                .departmentId(department.getId())
                .roomType("URGENCY")
                .name("Reanimation")
                .capacite(1)
                .build());

        roomService.createRoom(RoomCreateRequest.builder()
                .departmentId(department.getId())
                .roomType("URGENCY")
                .name("Salle de Surveillance")
                .capacite(1)
                .build());
    }
}
