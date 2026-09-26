package ma.ensi.hmc.modules.infrastructure.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import ma.ensi.hmc.core.dto.api.SuccessResponse;
import ma.ensi.hmc.modules.infrastructure.dto.BedDTO;
import ma.ensi.hmc.modules.infrastructure.dto.RoomCreateRequest;
import ma.ensi.hmc.modules.infrastructure.dto.RoomResponseDTO;
import ma.ensi.hmc.modules.infrastructure.dto.RoomStatsDTO;
import ma.ensi.hmc.modules.infrastructure.dto.RoomUpdateRequest;
import ma.ensi.hmc.modules.infrastructure.service.RoomService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/rooms")
@CrossOrigin(origins = "http://localhost:4200")
@RequiredArgsConstructor
@Tag(name = "Rooms", description = "CRUD operations for consultation/urgency rooms (IT_MANAGER, DIRECTOR only)")
@PreAuthorize("isAuthenticated() and hasAnyAuthority('IT_MANAGER', 'DIRECTOR')")
public class RoomController {

    private final RoomService roomService;

    @Operation(summary = "Create a new room (CONSULTATION or URGENCY)")
    @PostMapping
    public ResponseEntity<SuccessResponse<RoomResponseDTO>> createRoom(@RequestBody RoomCreateRequest request) {
        RoomResponseDTO created = roomService.createRoom(request);
        return ResponseEntity.ok(SuccessResponse.<RoomResponseDTO>builder()
                .status(201)
                .title("Created")
                .message("Room created successfully")
                .data(created)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "List rooms (optionally filtered by departmentId and/or type)")
    @GetMapping
    @PreAuthorize("isAuthenticated() and hasAnyAuthority('IT_MANAGER', 'DIRECTOR', 'DOCTOR')")
    public ResponseEntity<SuccessResponse<List<RoomResponseDTO>>> getRooms(
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) String type) {
        List<RoomResponseDTO> rooms = roomService.getRooms(departmentId, type);
        return ResponseEntity.ok(SuccessResponse.<List<RoomResponseDTO>>builder()
                .status(200)
                .title("Success")
                .message("Rooms fetched successfully")
                .data(rooms)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "List the allowed URGENCY room names (the fixed catalog the frontend should use instead of hardcoding it)")
    @GetMapping("/urgency-room-names")
    @PreAuthorize("isAuthenticated() and hasAnyAuthority('IT_MANAGER', 'DIRECTOR', 'DOCTOR')")
    public ResponseEntity<SuccessResponse<List<String>>> getUrgencyRoomNames() {
        List<String> names = roomService.getUrgencyRoomNames();
        return ResponseEntity.ok(SuccessResponse.<List<String>>builder()
                .status(200)
                .title("Success")
                .message("Urgency room names fetched successfully")
                .data(names)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "Get room statistics (total/urgency/consultation rooms, total/available beds)")
    @GetMapping("/stats")
    @PreAuthorize("isAuthenticated() and hasAnyAuthority('IT_MANAGER', 'DIRECTOR', 'DOCTOR')")
    public ResponseEntity<SuccessResponse<RoomStatsDTO>> getStats() {
        RoomStatsDTO stats = roomService.getStats();
        return ResponseEntity.ok(SuccessResponse.<RoomStatsDTO>builder()
                .status(200)
                .title("Success")
                .message("Room statistics fetched successfully")
                .data(stats)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "Get a room by id (includes bed summary for URGENCY rooms)")
    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated() and hasAnyAuthority('IT_MANAGER', 'DIRECTOR', 'DOCTOR')")
    public ResponseEntity<SuccessResponse<RoomResponseDTO>> getRoomById(@PathVariable Long id) {
        RoomResponseDTO room = roomService.getRoomById(id);
        return ResponseEntity.ok(SuccessResponse.<RoomResponseDTO>builder()
                .status(200)
                .title("Success")
                .message("Room fetched successfully")
                .data(room)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "Update a room (notes, status, head doctor or capacity depending on type)")
    @PutMapping("/{id}")
    public ResponseEntity<SuccessResponse<RoomResponseDTO>> updateRoom(@PathVariable Long id, @RequestBody RoomUpdateRequest request) {
        RoomResponseDTO updated = roomService.updateRoom(id, request);
        return ResponseEntity.ok(SuccessResponse.<RoomResponseDTO>builder()
                .status(200)
                .title("Updated")
                .message("Room updated successfully")
                .data(updated)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "Delete a room (rejected if it has occupied beds)")
    @DeleteMapping("/{id}")
    public ResponseEntity<SuccessResponse<Void>> deleteRoom(@PathVariable Long id) {
        roomService.deleteRoom(id);
        return ResponseEntity.ok(SuccessResponse.<Void>builder()
                .status(200)
                .title("Deleted")
                .message("Room deleted successfully")
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "List the beds of a room")
    @GetMapping("/{id}/beds")
    @PreAuthorize("isAuthenticated() and hasAnyAuthority('IT_MANAGER', 'DIRECTOR', 'DOCTOR')")
    public ResponseEntity<SuccessResponse<List<BedDTO>>> getBeds(@PathVariable Long id) {
        List<BedDTO> beds = roomService.getBeds(id);
        return ResponseEntity.ok(SuccessResponse.<List<BedDTO>>builder()
                .status(200)
                .title("Success")
                .message("Beds fetched successfully")
                .data(beds)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @Operation(summary = "Add a bed to an URGENCY room (rejected once the room's capacite is reached)")
    @PostMapping("/{id}/beds")
    public ResponseEntity<SuccessResponse<BedDTO>> addBed(@PathVariable Long id) {
        BedDTO bed = roomService.addBed(id);
        return ResponseEntity.ok(SuccessResponse.<BedDTO>builder()
                .status(201)
                .title("Created")
                .message("Bed added successfully")
                .data(bed)
                .timestamp(LocalDateTime.now())
                .build());
    }
}
