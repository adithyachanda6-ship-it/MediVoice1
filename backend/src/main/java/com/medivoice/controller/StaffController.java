package com.medivoice.controller;

import com.medivoice.dto.Dtos.*;
import com.medivoice.service.ComplaintService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/staff")
public class StaffController {
    private final ComplaintService complaints;
    public StaffController(ComplaintService complaints) { this.complaints = complaints; }

    @GetMapping("/complaints")
    public List<ComplaintView> queue(Authentication auth) { return complaints.staffQueue(auth.getName()); }

    @PutMapping("/complaints/{id}/status")
    public ComplaintView status(@PathVariable Long id, @Valid @RequestBody StatusRequest r, Authentication auth) {
        return complaints.updateStatus(id, r, auth.getName());
    }
}
