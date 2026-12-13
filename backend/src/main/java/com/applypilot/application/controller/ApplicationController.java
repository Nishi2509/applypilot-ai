package com.applypilot.application.controller;

import com.applypilot.application.dto.*;
import com.applypilot.application.service.ApplicationService;
import com.applypilot.application.service.ApplicationExcelExporter;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/applications")
public class ApplicationController {
    private final ApplicationService service;
    public ApplicationController(ApplicationService service) { this.service = service; }
    @GetMapping public List<ApplicationResponse> list(Authentication auth) { return service.list(userId(auth)); }
    @GetMapping("/export.xlsx") public ResponseEntity<byte[]> exportExcel(Authentication auth) {
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
            .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename("applications.xlsx").build().toString())
            .header(HttpHeaders.CACHE_CONTROL, "no-store")
            .body(ApplicationExcelExporter.export(service.list(userId(auth))));
    }
    @PostMapping("/manual") public ApplicationResponse createManual(Authentication auth, @Valid @RequestBody ManualApplicationRequest request) { return service.createManual(userId(auth), request); }
    @PostMapping("/manual-email-drafts") public EmailDraftResponse createEmailDraft(Authentication auth, @Valid @RequestBody ManualEmailDraftRequest request) { return service.createEmailDraft(userId(auth), request); }
    @PostMapping("/google-sheet-email-drafts") public GoogleSheetDraftImportResponse importGoogleSheetDrafts(Authentication auth, @Valid @RequestBody GoogleSheetDraftImportRequest request) { return service.importGoogleSheetDrafts(userId(auth), request); }
    @GetMapping("/email-drafts") public List<EmailDraftResponse> emailDrafts(Authentication auth) { return service.emailDrafts(userId(auth)); }
    @PatchMapping("/{id}/email-draft") public EmailDraftResponse updateEmailDraft(Authentication auth, @PathVariable UUID id, @Valid @RequestBody EmailDraftUpdateRequest request) { return service.updateEmailDraft(userId(auth), id, request); }
    @DeleteMapping("/{id}/email-draft") public ResponseEntity<Void> deleteEmailDraft(Authentication auth, @PathVariable UUID id) { service.deleteEmailDraft(userId(auth), id); return ResponseEntity.noContent().build(); }
    @PostMapping("/{id}/approve-email") public EmailDraftResponse approveEmail(Authentication auth, @PathVariable UUID id) { return service.approveEmailDraft(userId(auth), id); }
    @PostMapping("/{id}/send-email") public EmailDraftResponse sendEmail(Authentication auth, @PathVariable UUID id) { return service.sendApprovedEmail(userId(auth), id); }
    @PatchMapping("/{id}/status") public ApplicationResponse updateStatus(Authentication auth, @PathVariable UUID id, @Valid @RequestBody ApplicationStatusRequest request) { return service.updateStatus(userId(auth), id, request); }
    @PatchMapping("/{id}/applied-via") public ApplicationResponse updateAppliedVia(Authentication auth, @PathVariable UUID id, @Valid @RequestBody ApplicationPlatformRequest request) { return service.updateAppliedVia(userId(auth), id, request); }
    @PatchMapping("/{id}/hr-contact") public ApplicationResponse updateHrContact(Authentication auth, @PathVariable UUID id, @Valid @RequestBody ApplicationHrContactRequest request) { return service.updateHrContact(userId(auth), id, request); }
    private UUID userId(Authentication auth) { return (UUID) auth.getPrincipal(); }
}
