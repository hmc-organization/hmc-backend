package ma.ensi.hmc.modules.infrastructure.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import ma.ensi.hmc.core.dto.api.SuccessResponse;
import ma.ensi.hmc.modules.infrastructure.dto.BedDTO;
import ma.ensi.hmc.modules.infrastructure.dto.BedStatusUpdateRequest;
import ma.ensi.hmc.modules.infrastructure.service.RoomService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/beds")
@CrossOrigin(origins = "http://localhost:4200")
@RequiredArgsConstructor
@Tag(name = "Beds", description = "Bed status management")
@PreAuthorize("isAuthenticated() and hasAnyAuthority('IT_MANAGER', 'DIRECTOR')")
public class BedController {

    private final RoomService roomService;

    @Operation(summary = "Change a bed's status (AVAILABLE, OCCUPIED or RESERVED)")
    @PatchMapping("/{bedId}/status")
    public ResponseEntity<SuccessResponse<BedDTO>> updateBedStatus(@PathVariable Long bedId, @RequestBody BedStatusUpdateRequest request) {
        BedDTO updated = roomService.updateBedStatus(bedId, request);
        return ResponseEntity.ok(SuccessResponse.<BedDTO>builder()
                .status(200)
                .title("Updated")
                .message("Bed status updated successfully")
                .data(updated)
                .timestamp(LocalDateTime.now())
                .build());
    }
}
