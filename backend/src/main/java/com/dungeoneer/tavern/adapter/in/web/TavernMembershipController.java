package com.dungeoneer.tavern.adapter.in.web;

import com.dungeoneer.tavern.application.port.in.ManageTavernMembershipUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/taverns/{tavernId}/members")
@Tag(name = "Tavern Memberships", description = "Join requests, approvals, role management, and leaving Taverns")
public class TavernMembershipController {

    private final ManageTavernMembershipUseCase membershipUseCase;
    private final TavernWebMapper mapper;

    public TavernMembershipController(ManageTavernMembershipUseCase membershipUseCase, TavernWebMapper mapper) {
        this.membershipUseCase = membershipUseCase;
        this.mapper = mapper;
    }

    @PostMapping("/join")
    @Operation(summary = "Request to join a Tavern as DRUNKARD (creates PENDING request)")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Join request created (PENDING)"),
            @ApiResponse(responseCode = "404", description = "Tavern not found or invalid invite code"),
            @ApiResponse(responseCode = "409", description = "Membership or pending request already exists")
    })
    public ResponseEntity<TavernMemberResponse> requestJoin(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID tavernId,
            @RequestBody(required = false) JoinTavernRequest request) {
        TavernMemberResponse response = mapper.toResponse(
                membershipUseCase.requestJoin(userId, tavernId, mapper.toCommand(request))
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @Operation(summary = "List Tavern members (approved members only)")
    public ResponseEntity<List<TavernMemberResponse>> listMembers(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID tavernId) {
        List<TavernMemberResponse> responses = membershipUseCase.listMembers(userId, tavernId)
                .stream()
                .map(mapper::toResponse)
                .toList();
        return ResponseEntity.ok(responses);
    }

    @PostMapping("/{memberId}/approve")
    @Operation(summary = "Approve a PENDING join request (BARKEEPER or WAITER; enforces 100-collaborator cap)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Member approved"),
            @ApiResponse(responseCode = "403", description = "Access denied"),
            @ApiResponse(responseCode = "422", description = "Tavern 100-collaborator capacity exceeded")
    })
    public ResponseEntity<TavernMemberResponse> approveMember(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID tavernId,
            @PathVariable UUID memberId) {
        return ResponseEntity.ok(mapper.toResponse(
                membershipUseCase.approveMember(userId, tavernId, memberId)
        ));
    }

    @PostMapping("/{memberId}/reject")
    @Operation(summary = "Reject a PENDING join request (BARKEEPER or WAITER)")
    public ResponseEntity<TavernMemberResponse> rejectMember(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID tavernId,
            @PathVariable UUID memberId) {
        return ResponseEntity.ok(mapper.toResponse(
                membershipUseCase.rejectMember(userId, tavernId, memberId)
        ));
    }

    @PostMapping("/{memberId}/promote")
    @Operation(summary = "Promote an APPROVED DRUNKARD to WAITER (BARKEEPER or WAITER)")
    public ResponseEntity<TavernMemberResponse> promoteToWaiter(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID tavernId,
            @PathVariable UUID memberId) {
        return ResponseEntity.ok(mapper.toResponse(
                membershipUseCase.promoteToWaiter(userId, tavernId, memberId)
        ));
    }

    @PostMapping("/{memberId}/demote")
    @Operation(summary = "Demote an APPROVED WAITER to DRUNKARD (BARKEEPER or WAITER)")
    public ResponseEntity<TavernMemberResponse> demoteToDrunkard(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID tavernId,
            @PathVariable UUID memberId) {
        return ResponseEntity.ok(mapper.toResponse(
                membershipUseCase.demoteToDrunkard(userId, tavernId, memberId)
        ));
    }

    @DeleteMapping("/{memberId}")
    @Operation(summary = "Remove a collaborator from the Tavern (BARKEEPER or WAITER; cannot remove BARKEEPER)")
    public ResponseEntity<Void> removeMember(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID tavernId,
            @PathVariable UUID memberId) {
        membershipUseCase.removeMember(userId, tavernId, memberId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/me")
    @Operation(summary = "Voluntarily leave a Tavern (WAITER or DRUNKARD)")
    public ResponseEntity<Void> leaveTavern(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID tavernId) {
        membershipUseCase.leaveTavern(userId, tavernId);
        return ResponseEntity.noContent().build();
    }
}
