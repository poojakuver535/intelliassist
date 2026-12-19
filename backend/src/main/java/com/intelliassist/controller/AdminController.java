package com.intelliassist.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.intelliassist.dto.AdminDashboardResponse;
import com.intelliassist.dto.AdminUserResponse;
import com.intelliassist.dto.DocumentResponse;
import com.intelliassist.dto.TicketResponse;
import com.intelliassist.dto.UpdateTicketStatusRequest;
import com.intelliassist.entity.TicketStatus;
import com.intelliassist.security.UserPrincipal;
import com.intelliassist.service.DashboardService;
import com.intelliassist.service.DocumentService;
import com.intelliassist.service.TicketService;

import jakarta.validation.Valid;

/** Everything under /api/admin requires ROLE_ADMIN (enforced in SecurityConfig). */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final DashboardService dashboardService;
    private final TicketService ticketService;
    private final DocumentService documentService;

    public AdminController(DashboardService dashboardService, TicketService ticketService,
                           DocumentService documentService) {
        this.dashboardService = dashboardService;
        this.ticketService = ticketService;
        this.documentService = documentService;
    }

    @GetMapping("/dashboard")
    public AdminDashboardResponse dashboard() {
        return dashboardService.adminDashboard();
    }

    @GetMapping("/users")
    public List<AdminUserResponse> customers() {
        return dashboardService.listCustomers();
    }

    // ------------------------------------------------------------------ tickets

    /** Optional filter: /api/admin/tickets?status=OPEN */
    @GetMapping("/tickets")
    public List<TicketResponse> tickets(@RequestParam(required = false) TicketStatus status) {
        return ticketService.listAll(status);
    }

    @GetMapping("/tickets/{id}")
    public TicketResponse ticket(@PathVariable Long id) {
        return ticketService.getById(id);
    }

    @PatchMapping("/tickets/{id}/status")
    public TicketResponse updateStatus(@PathVariable Long id, @Valid @RequestBody UpdateTicketStatusRequest request) {
        return ticketService.updateStatus(id, request);
    }

    // ------------------------------------------------------- knowledge base

    @PostMapping(value = "/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentResponse upload(@AuthenticationPrincipal UserPrincipal principal,
                                   @RequestPart("file") MultipartFile file,
                                   @RequestParam(value = "title", required = false) String title) {
        return documentService.upload(file, title, principal.id());
    }

    @GetMapping("/documents")
    public List<DocumentResponse> documents() {
        return documentService.list();
    }

    @DeleteMapping("/documents/{id}")
    public ResponseEntity<Void> deleteDocument(@PathVariable Long id) {
        documentService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
