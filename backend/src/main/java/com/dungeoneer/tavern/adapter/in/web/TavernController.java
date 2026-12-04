package com.dungeoneer.tavern.adapter.in.web;

import com.dungeoneer.tavern.application.port.in.ManageTavernMembershipUseCase;
import com.dungeoneer.tavern.application.port.in.ManageTavernUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/taverns")
@Tag(name = "Taverns", description = "Homebrew communities (Tabernas) management")
public class TavernController {

    private final ManageTavernUseCase manageTavernUseCase;
    private final ManageTavernMembershipUseCase membershipUseCase;
    private final TavernWebMapper mapper;

    public TavernController(
            ManageTavernUseCase manageTavernUseCase,
            ManageTavernMembershipUseCase membershipUseCase,
            TavernWebMapper mapper) {
        this.manageTavernUseCase = manageTavernUseCase;
        this.membershipUseCase = membershipUseCase;
        this.mapper = mapper;
    }

    @PostMapping
    @Operation(summary = "Create a new Tavern (requires DUNGEON_MASTER role)")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Tavern created"),
            @ApiResponse(responseCode = "403", description = "User lacks DUNGEON_MASTER role"),
            @ApiResponse(responseCode = "422", description = "Validation error")
    })
    public ResponseEntity<TavernResponse> createTavern(
            @RequestHeader("X-User-Id") UUID userId,
            @RequestHeader(value = "X-User-Roles", required = false) String rolesHeader,
            @Valid @RequestBody CreateTavernRequest request) {
        Set<String> roles = mapper.parseRolesHeader(rolesHeader);
        TavernResponse response = mapper.toResponse(
                manageTavernUseCase.createTavern(userId, roles, mapper.toCommand(request))
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/join")
    @Operation(summary = "Request to join a Tavern using only an invite code")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Join request created (PENDING)"),
            @ApiResponse(responseCode = "404", description = "Invalid invite code"),
            @ApiResponse(responseCode = "409", description = "Membership or pending request already exists")
    })
    public ResponseEntity<TavernMemberResponse> joinByInviteCode(
            @RequestHeader("X-User-Id") UUID userId,
            @RequestBody JoinTavernRequest request) {
        String code = request != null ? request.inviteCode() : null;
        TavernMemberResponse response = mapper.toResponse(
                membershipUseCase.requestJoinByInviteCode(userId, code)
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @Operation(summary = "List active PUBLIC Taverns (directory)")
    public ResponseEntity<List<TavernResponse>> listPublicTaverns(
            @RequestHeader("X-User-Id") UUID userId) {
        List<TavernResponse> responses = manageTavernUseCase.listPublicTaverns(userId)
                .stream()
                .map(mapper::toResponse)
                .toList();
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/my")
    @Operation(summary = "List active Taverns where the current user is an approved member")
    public ResponseEntity<List<TavernResponse>> listMyTaverns(
            @RequestHeader("X-User-Id") UUID userId) {
        List<TavernResponse> responses = manageTavernUseCase.listMyTaverns(userId)
                .stream()
                .map(mapper::toResponse)
                .toList();
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get Tavern details")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Tavern found"),
            @ApiResponse(responseCode = "403", description = "Private Tavern access denied"),
            @ApiResponse(responseCode = "404", description = "Tavern not found or invalid invite code")
    })
    public ResponseEntity<TavernResponse> getTavernDetails(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID id,
            @RequestParam(required = false) String inviteCode) {
        TavernResponse response = mapper.toResponse(
                manageTavernUseCase.getTavernDetails(userId, id, inviteCode)
        );
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update Tavern metadata and visibility (BARKEEPER or WAITER)")
    public ResponseEntity<TavernResponse> updateTavern(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateTavernRequest request) {
        TavernResponse response = mapper.toResponse(
                manageTavernUseCase.updateTavern(userId, id, mapper.toCommand(request))
        );
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/invite-code/regenerate")
    @Operation(summary = "Regenerate Tavern invite code (BARKEEPER or WAITER)")
    public ResponseEntity<TavernResponse> regenerateInviteCode(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID id) {
        TavernResponse response = mapper.toResponse(
                manageTavernUseCase.regenerateInviteCode(userId, id)
        );
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Soft-delete a Tavern (exclusively BARKEEPER)")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Tavern soft-deleted"),
            @ApiResponse(responseCode = "403", description = "Only Barkeeper can delete Tavern"),
            @ApiResponse(responseCode = "404", description = "Tavern not found")
    })
    public ResponseEntity<Void> deleteTavern(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID id) {
        manageTavernUseCase.deleteTavern(userId, id);
        return ResponseEntity.noContent().build();
    }
}
