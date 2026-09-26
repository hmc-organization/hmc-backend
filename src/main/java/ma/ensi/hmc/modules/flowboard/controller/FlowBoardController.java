package ma.ensi.hmc.modules.flowboard.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.ensi.hmc.core.dto.api.SuccessResponse;
import ma.ensi.hmc.modules.flowboard.dto.FlowBoardCardDTO;
import ma.ensi.hmc.modules.flowboard.dto.FlowBoardResponseDTO;
import ma.ensi.hmc.modules.flowboard.dto.TransferRequest;
import ma.ensi.hmc.modules.flowboard.service.FlowBoardService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/flow-board")
@CrossOrigin(origins = "http://localhost:4200")
@RequiredArgsConstructor
@Tag(name = "Patient Flow Board", description = "Real-time tracking of emergency patients across urgency/surgery/recovery blocks")
@PreAuthorize("isAuthenticated() and hasAnyAuthority('DOCTOR', 'RECEPTIONIST', 'DIRECTOR')")
public class FlowBoardController {

    private final FlowBoardService flowBoardService;

    @Operation(summary = "Get the current flow board: all active emergency patients grouped by stage, plus recovery zone occupancy")
    @GetMapping
    public ResponseEntity<SuccessResponse<FlowBoardResponseDTO>> getBoard() {
        FlowBoardResponseDTO board = flowBoardService.getBoard();
        return ResponseEntity.ok(SuccessResponse.<FlowBoardResponseDTO>builder()
                .status(200).title("Success").message("Flow board fetched successfully")
                .data(board).timestamp(LocalDateTime.now()).build());
    }

    @Operation(summary = "Transfer a patient to another stage (auto-assigns/frees a bed and notifies the assigned doctor)")
    @PostMapping("/{appointmentId}/transfer")
    public ResponseEntity<SuccessResponse<FlowBoardCardDTO>> transfer(
            @PathVariable Long appointmentId, @Valid @RequestBody TransferRequest request) {
        FlowBoardCardDTO card = flowBoardService.transfer(appointmentId, request.getTargetStage());
        return ResponseEntity.ok(SuccessResponse.<FlowBoardCardDTO>builder()
                .status(200).title("Success").message("Patient transferred successfully")
                .data(card).timestamp(LocalDateTime.now()).build());
    }
}
