package com.medivoice.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity @Table(name = "complaint_history")
@Getter @Setter @NoArgsConstructor
public class ComplaintHistory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "complaint_id") private Complaint complaint;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "changed_by") private User changedBy;
    @Column(name = "old_status") private String oldStatus;
    @Column(name = "new_status", nullable = false) private String newStatus;
    @Column(columnDefinition = "TEXT") private String remarks;
    @Column(name = "created_at") private LocalDateTime createdAt;

    @PrePersist void onCreate() { createdAt = LocalDateTime.now(); }
}
