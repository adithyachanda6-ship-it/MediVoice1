package com.medivoice.controller;

import com.medivoice.dto.Dtos.*;
import com.medivoice.entity.*;
import com.medivoice.repository.UserRepository;
import com.medivoice.service.*;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final ComplaintService complaints;
    private final FeedbackService feedback;
    private final UserRepository users;
    public AdminController(ComplaintService complaints, FeedbackService feedback, UserRepository users) {
        this.complaints = complaints; this.feedback = feedback; this.users = users;
    }

    @GetMapping("/complaints")
    public Map<String, Object> list(@RequestParam(required = false) ComplaintStatus status,
                                    @RequestParam(required = false) String category,
                                    @RequestParam(required = false) Long departmentId,
                                    @RequestParam(required = false) String q,
                                    @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "10") int size) {
        return complaints.adminList(status, category, departmentId, q, page, size);
    }

    @PutMapping("/complaints/{id}/status")
    public ComplaintView status(@PathVariable Long id, @Valid @RequestBody StatusRequest r, Authentication auth) {
        return complaints.updateStatus(id, r, auth.getName());
    }

    @PutMapping("/complaints/{id}/assign")
    public ComplaintView assign(@PathVariable Long id, @RequestBody AssignRequest r, Authentication auth) {
        return complaints.assign(id, r, auth.getName());
    }

    @GetMapping("/feedback")
    public List<FeedbackView> feedback() { return feedback.all(); }

    @GetMapping("/reports")
    public Map<String, Object> reports() { return feedback.reports(); }

    @GetMapping("/staff")
    public List<UserSummary> staff() {
        return users.findByRole(Role.STAFF).stream().map(u -> new UserSummary(u.getId(), u.getFullName())).toList();
    }
}
