package com.medivoice.service;

import com.medivoice.dto.Dtos.*;
import com.medivoice.entity.*;
import com.medivoice.exception.ApiException;
import com.medivoice.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
@Transactional
public class FeedbackService {
    private final FeedbackRepository feedback;
    private final UserRepository users;
    private final DepartmentRepository departments;
    private final ComplaintRepository complaints;

    public FeedbackService(FeedbackRepository feedback, UserRepository users, DepartmentRepository departments, ComplaintRepository complaints) {
        this.feedback = feedback; this.users = users; this.departments = departments; this.complaints = complaints;
    }

    public Map<String, String> submit(String email, FeedbackRequest r) {
        User patient = users.findByEmail(email).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Please sign in again."));
        Department d = r.departmentId() == null ? null : departments.findById(r.departmentId())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Unknown department."));
        Feedback f = new Feedback();
        f.setPatient(patient); f.setDepartment(d); f.setRating(r.rating());
        f.setComments(r.comments() == null || r.comments().isBlank() ? null : r.comments().trim());
        feedback.save(f);
        return Map.of("message", "Thank you for your feedback.");
    }

    @Transactional(readOnly = true)
    public List<FeedbackView> all() {
        return feedback.findAllByOrderByCreatedAtDesc().stream().map(f -> new FeedbackView(f.getId(), f.getPatient().getFullName(),
                f.getDepartment() == null ? "General" : f.getDepartment().getDepartmentName(), f.getRating(), f.getComments(), f.getCreatedAt())).toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> reports() {
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (ComplaintStatus s : ComplaintStatus.values()) byStatus.put(s.name(), 0L);
        long total = 0;
        for (Object[] r : complaints.countByStatus()) { byStatus.put(((ComplaintStatus) r[0]).name(), (Long) r[1]); total += (Long) r[1]; }

        Map<String, Long> byDept = new LinkedHashMap<>();
        for (Object[] r : complaints.countByDepartment()) byDept.merge(r[0] == null ? "Unassigned" : (String) r[0], (Long) r[1], Long::sum);

        List<Map<String, Object>> ratings = new ArrayList<>();
        long count = 0;
        for (Object[] r : feedback.ratingByDepartment()) {
            count += (Long) r[2];
            ratings.add(Map.of("department", r[0] == null ? "General" : r[0], "average", round1((Double) r[1]), "count", r[2]));
        }
        Double avg = feedback.averageRating();
        return Map.of("totalComplaints", total, "byStatus", byStatus, "byDepartment", byDept,
                "totalFeedback", count, "averageRating", avg == null ? 0.0 : round1(avg), "ratingByDepartment", ratings);
    }

    private double round1(double v) { return Math.round(v * 10.0) / 10.0; }
}
