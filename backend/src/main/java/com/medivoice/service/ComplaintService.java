package com.medivoice.service;

import com.medivoice.dto.Dtos.*;
import com.medivoice.entity.*;
import com.medivoice.exception.ApiException;
import com.medivoice.repository.*;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.security.SecureRandom;
import java.time.Year;
import java.util.*;

@Service
@Transactional
public class ComplaintService {
    public static final List<String> CATEGORIES = List.of("Doctor behaviour", "Nursing services", "Hospital cleanliness",
            "Waiting time", "Billing and payments", "Pharmacy services", "Laboratory services", "Other");
    private static final SecureRandom RNG = new SecureRandom();

    private final ComplaintRepository complaints;
    private final UserRepository users;
    private final DepartmentRepository departments;
    private final ComplaintResponseRepository responses;
    private final ComplaintHistoryRepository history;

    public ComplaintService(ComplaintRepository complaints, UserRepository users, DepartmentRepository departments,
                            ComplaintResponseRepository responses, ComplaintHistoryRepository history) {
        this.complaints = complaints; this.users = users; this.departments = departments;
        this.responses = responses; this.history = history;
    }

    // ---------- helpers ----------
    private User user(String email) {
        return users.findByEmail(email).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Please sign in again."));
    }
    private ApiException notFound() { return new ApiException(HttpStatus.NOT_FOUND, "Complaint not found."); }
    private boolean sameId(User a, User b) { return a != null && b != null && a.getId().equals(b.getId()); }

    private boolean canView(Complaint c, User u) {
        return switch (u.getRole()) {
            case ADMIN -> true;
            case PATIENT -> sameId(c.getPatient(), u);
            case STAFF -> sameId(c.getAssignedTo(), u);
        };
    }
    private Complaint accessible(Complaint c, User u) {
        if (!canView(c, u)) throw notFound();   // 404 so existence is not leaked
        return c;
    }
    private String newTrackingId() {
        String id;
        do { id = "MV-" + Year.now().getValue() + "-" + String.format("%06d", RNG.nextInt(1_000_000)); }
        while (complaints.existsByTrackingId(id));
        return id;
    }
    private void log(Complaint c, User by, ComplaintStatus old, ComplaintStatus now, String remarks) {
        ComplaintHistory h = new ComplaintHistory();
        h.setComplaint(c); h.setChangedBy(by);
        h.setOldStatus(old == null ? null : old.name()); h.setNewStatus(now.name()); h.setRemarks(remarks);
        history.save(h);
    }
    private ComplaintView view(Complaint c, boolean detail) {
        List<ResponseView> rs = List.of();
        List<HistoryView> hs = List.of();
        if (detail) {
            rs = responses.findByComplaintOrderByIdAsc(c).stream().map(r -> new ResponseView(
                    r.getResponder().getFullName(), r.getResponder().getRole().name(), r.getResponseMessage(), r.getCreatedAt())).toList();
            hs = history.findByComplaintOrderByIdAsc(c).stream().map(h -> new HistoryView(
                    h.getChangedBy().getFullName(), h.getOldStatus(), h.getNewStatus(), h.getRemarks(), h.getCreatedAt())).toList();
        }
        Department d = c.getDepartment();
        User a = c.getAssignedTo();
        return new ComplaintView(c.getId(), c.getTrackingId(), c.getCategory(), c.getSubject(), c.getDescription(),
                c.getStatus().name(), d == null ? null : d.getId(), d == null ? null : d.getDepartmentName(),
                a == null ? null : a.getId(), a == null ? null : a.getFullName(), c.getPatient().getFullName(),
                c.getCreatedAt(), c.getUpdatedAt(), rs, hs);
    }

    // ---------- patient ----------
    public Map<String, String> create(String email, ComplaintRequest r) {
        User patient = user(email);
        if (!CATEGORIES.contains(r.category())) throw new ApiException(HttpStatus.BAD_REQUEST, "Unknown complaint category.");
        Department d = r.departmentId() == null ? null : departments.findById(r.departmentId())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Unknown department."));
        Complaint c = new Complaint();
        c.setPatient(patient); c.setDepartment(d); c.setCategory(r.category());
        c.setSubject(r.subject().trim()); c.setDescription(r.description().trim());
        c.setStatus(ComplaintStatus.PENDING); c.setTrackingId(newTrackingId());
        complaints.save(c);
        log(c, patient, null, ComplaintStatus.PENDING, "Complaint submitted");
        return Map.of("trackingId", c.getTrackingId(), "status", "PENDING", "message", "Complaint submitted successfully.");
    }

    @Transactional(readOnly = true)
    public List<ComplaintView> mine(String email) {
        return complaints.findByPatientOrderByCreatedAtDesc(user(email)).stream().map(c -> view(c, false)).toList();
    }

    // ---------- shared detail ----------
    @Transactional(readOnly = true)
    public ComplaintView getById(Long id, String email) {
        User u = user(email);
        return view(accessible(complaints.findById(id).orElseThrow(this::notFound), u), true);
    }

    @Transactional(readOnly = true)
    public ComplaintView getByTracking(String trackingId, String email) {
        User u = user(email);
        return view(accessible(complaints.findByTrackingId(trackingId.trim().toUpperCase()).orElseThrow(this::notFound), u), true);
    }

    // ---------- admin / staff ----------
    @Transactional(readOnly = true)
    public Map<String, Object> adminList(ComplaintStatus status, String category, Long departmentId, String q, int page, int size) {
        Pageable p = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50), Sort.by("createdAt").descending());
        Page<Complaint> result = complaints.search(status, category == null ? "" : category, departmentId, q == null ? "" : q.trim(), p);
        return Map.of("content", result.getContent().stream().map(c -> view(c, false)).toList(),
                "page", result.getNumber(), "totalPages", result.getTotalPages(), "totalElements", result.getTotalElements());
    }

    @Transactional(readOnly = true)
    public List<ComplaintView> staffQueue(String email) {
        return complaints.findByAssignedToOrderByCreatedAtDesc(user(email)).stream().map(c -> view(c, false)).toList();
    }

    public ComplaintView updateStatus(Long id, StatusRequest r, String email) {
        User actor = user(email);
        Complaint c = accessible(complaints.findById(id).orElseThrow(this::notFound), actor);
        if (actor.getRole() == Role.STAFF && r.status() != ComplaintStatus.IN_PROGRESS && r.status() != ComplaintStatus.RESOLVED)
            throw new ApiException(HttpStatus.FORBIDDEN, "Staff can only set IN_PROGRESS or RESOLVED.");
        if (r.status() == ComplaintStatus.REJECTED && (r.remarks() == null || r.remarks().isBlank()))
            throw new ApiException(HttpStatus.BAD_REQUEST, "Please record the reason for rejecting this complaint.");
        ComplaintStatus old = c.getStatus();
        c.setStatus(r.status());
        complaints.save(c);
        log(c, actor, old, r.status(), r.remarks());
        return view(c, true);
    }

    public ComplaintView assign(Long id, AssignRequest r, String email) {
        User actor = user(email);
        if (r.departmentId() == null && r.staffId() == null)
            throw new ApiException(HttpStatus.BAD_REQUEST, "Choose a department or a staff member.");
        Complaint c = complaints.findById(id).orElseThrow(this::notFound);
        List<String> notes = new ArrayList<>();
        if (r.departmentId() != null) {
            Department d = departments.findById(r.departmentId()).orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Unknown department."));
            c.setDepartment(d); notes.add("department " + d.getDepartmentName());
        }
        if (r.staffId() != null) {
            User s = users.findById(r.staffId()).filter(x -> x.getRole() == Role.STAFF)
                    .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Unknown staff member."));
            c.setAssignedTo(s); notes.add("staff " + s.getFullName());
        }
        complaints.save(c);
        log(c, actor, c.getStatus(), c.getStatus(), "Assigned to " + String.join(", ", notes));
        return view(c, true);
    }

    public ComplaintView addResponse(Long id, ResponseRequest r, String email) {
        User actor = user(email);
        Complaint c = accessible(complaints.findById(id).orElseThrow(this::notFound), actor);
        ComplaintResponse resp = new ComplaintResponse();
        resp.setComplaint(c); resp.setResponder(actor); resp.setResponseMessage(r.message().trim());
        responses.save(resp);
        return view(c, true);
    }
}
