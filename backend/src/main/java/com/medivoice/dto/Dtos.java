package com.medivoice.dto;

import com.medivoice.entity.ComplaintStatus;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
import java.util.List;

public final class Dtos {
    private Dtos() {}

    // ---- requests ----
    public record RegisterRequest(
        @NotBlank(message = "Full name is required") @Size(max = 100) String fullName,
        @NotBlank(message = "Email is required") @Email(message = "Enter a valid email") @Size(max = 150) String email,
        @Pattern(regexp = "^$|^[0-9+\\- ]{7,15}$", message = "Enter a valid phone number") String phone,
        @NotBlank(message = "Password is required") @Size(min = 8, max = 72, message = "Password must be 8-72 characters") String password) {}

    public record LoginRequest(@NotBlank(message = "Email is required") String email,
                               @NotBlank(message = "Password is required") String password) {}

    public record ComplaintRequest(Long departmentId,
        @NotBlank(message = "Choose a category") String category,
        @NotBlank(message = "Subject is required") @Size(max = 150) String subject,
        @NotBlank(message = "Description is required") @Size(max = 5000) String description) {}

    public record FeedbackRequest(Long departmentId,
        @NotNull(message = "Please choose a rating") @Min(value = 1, message = "Rating must be 1-5") @Max(value = 5, message = "Rating must be 1-5") Integer rating,
        @Size(max = 2000) String comments) {}

    public record StatusRequest(@NotNull(message = "Status is required") ComplaintStatus status,
                                @Size(max = 500) String remarks) {}

    public record AssignRequest(Long departmentId, Long staffId) {}

    public record ResponseRequest(@NotBlank(message = "Response cannot be empty") @Size(max = 2000) String message) {}

    // ---- views ----
    public record ResponseView(String responder, String role, String message, LocalDateTime createdAt) {}
    public record HistoryView(String changedBy, String oldStatus, String newStatus, String remarks, LocalDateTime createdAt) {}
    public record ComplaintView(Long id, String trackingId, String category, String subject, String description,
                                String status, Long departmentId, String department, Long assignedToId, String assignedTo,
                                String patientName, LocalDateTime createdAt, LocalDateTime updatedAt,
                                List<ResponseView> responses, List<HistoryView> history) {}
    public record FeedbackView(Long id, String patientName, String department, int rating, String comments, LocalDateTime createdAt) {}
    public record UserSummary(Long id, String fullName) {}
}
