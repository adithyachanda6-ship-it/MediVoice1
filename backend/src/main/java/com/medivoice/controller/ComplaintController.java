package com.medivoice.controller;

import com.medivoice.dto.Dtos.*;
import com.medivoice.service.ComplaintService;
import com.medivoice.service.FeedbackService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api")
public class ComplaintController {
    private final ComplaintService complaints;
    private final FeedbackService feedback;
    public ComplaintController(ComplaintService complaints, FeedbackService feedback) { this.complaints = complaints; this.feedback = feedback; }

    @PostMapping("/complaints")
    public ResponseEntity<Map<String, String>> submit(@Valid @RequestBody ComplaintRequest r, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(complaints.create(auth.getName(), r));
    }

    @GetMapping("/complaints/my")
    public List<ComplaintView> mine(Authentication auth) { return complaints.mine(auth.getName()); }

    @GetMapping("/complaints/track/{trackingId}")
    public ComplaintView track(@PathVariable String trackingId, Authentication auth) { return complaints.getByTracking(trackingId, auth.getName()); }

    @GetMapping("/complaints/{id}")
    public ComplaintView get(@PathVariable Long id, Authentication auth) { return complaints.getById(id, auth.getName()); }

    @PostMapping("/complaints/{id}/responses")
    public ResponseEntity<ComplaintView> respond(@PathVariable Long id, @Valid @RequestBody ResponseRequest r, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(complaints.addResponse(id, r, auth.getName()));
    }

    @PostMapping("/feedback")
    public ResponseEntity<Map<String, String>> feedback(@Valid @RequestBody FeedbackRequest r, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(feedback.submit(auth.getName(), r));
    }
}
