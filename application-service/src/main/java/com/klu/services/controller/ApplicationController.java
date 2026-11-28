package com.klu.services.controller;

import com.klu.services.dto.ApplicationRequestDTO;
import com.klu.services.dto.ApplicationResponseDTO;
import com.klu.services.dto.StatusUpdateDTO;
import com.klu.services.model.Application;
import com.klu.services.service.ApplicationService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/applications")
public class ApplicationController {

    @Autowired
    private ApplicationService applicationService;

    @PostMapping
    public ResponseEntity<ApplicationResponseDTO> applyForJob(
            @Valid @RequestBody ApplicationRequestDTO requestDTO,
            @AuthenticationPrincipal Jwt jwt) {
        requireOwner(requestDTO.getCandidateId(), jwt);
        Application application = Application.builder()
                .jobId(requestDTO.getJobId())
                .candidateId(requestDTO.getCandidateId())
                .resumeLink(requestDTO.getResumeLink())
                .status("APPLIED")
                .build();

        Application createdApp = applicationService.applyForJob(application, jwt.getSubject());
        return new ResponseEntity<>(ApplicationResponseDTO.fromEntity(createdApp), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApplicationResponseDTO> getApplicationById(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt) {
        Application application = applicationService.getApplicationOrThrow(id);
        requireOwnerOrRecruiter(application.getCandidateId(), jwt);
        return ResponseEntity.ok(ApplicationResponseDTO.fromEntity(application));
    }

    @GetMapping
    public ResponseEntity<List<ApplicationResponseDTO>> getAllApplications() {
        List<ApplicationResponseDTO> applications = applicationService.getAllApplications().stream()
                .map(ApplicationResponseDTO::fromEntity)
                .collect(Collectors.toList());
        return ResponseEntity.ok(applications);
    }

    @GetMapping("/candidate/{candidateId}")
    public ResponseEntity<List<ApplicationResponseDTO>> getApplicationsByCandidate(
            @PathVariable Long candidateId,
            @AuthenticationPrincipal Jwt jwt) {
        requireOwnerOrRecruiter(candidateId, jwt);
        List<ApplicationResponseDTO> list = applicationService.getApplicationsByCandidateId(candidateId)
                .stream()
                .map(ApplicationResponseDTO::fromEntity)
                .collect(Collectors.toList());
        return ResponseEntity.ok(list);
    }

    @GetMapping("/job/{jobId}")
    public ResponseEntity<List<ApplicationResponseDTO>> getApplicationsByJob(@PathVariable Long jobId) {
        List<ApplicationResponseDTO> list = applicationService.getApplicationsByJobId(jobId)
                .stream()
                .map(ApplicationResponseDTO::fromEntity)
                .collect(Collectors.toList());
        return ResponseEntity.ok(list);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteApplication(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt) {
        Application application = applicationService.getApplicationOrThrow(id);
        requireOwnerOrRecruiter(application.getCandidateId(), jwt);
        applicationService.deleteApplication(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<ApplicationResponseDTO> updateApplicationStatus(
            @PathVariable Long id,
            @Valid @RequestBody StatusUpdateDTO statusDTO) {
        Application updated = applicationService.updateApplicationStatus(id, statusDTO.getStatus());
        return ResponseEntity.ok(ApplicationResponseDTO.fromEntity(updated));
    }

    private void requireOwner(Long candidateId, Jwt jwt) {
        if (jwt == null || !candidateId.equals(getUserId(jwt))) {
            throw new AccessDeniedException("Candidate ID must match the authenticated user");
        }
    }

    private void requireOwnerOrRecruiter(Long candidateId, Jwt jwt) {
        if (jwt == null) {
            throw new AccessDeniedException("Authentication is required");
        }
        if (!"ROLE_RECRUITER".equals(jwt.getClaimAsString("role"))) {
            requireOwner(candidateId, jwt);
        }
    }

    private Long getUserId(Jwt jwt) {
        Object userIdClaim = jwt.getClaims().get("userId");
        if (userIdClaim instanceof Number) {
            return ((Number) userIdClaim).longValue();
        }
        if (userIdClaim instanceof String) {
            try {
                return Long.valueOf((String) userIdClaim);
            } catch (NumberFormatException e) {
                throw new AccessDeniedException("Token does not contain a valid user ID");
            }
        }
        throw new AccessDeniedException("Token does not contain a valid user ID");
    }
}
