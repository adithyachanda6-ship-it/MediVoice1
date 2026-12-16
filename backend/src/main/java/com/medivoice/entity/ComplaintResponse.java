package com.medivoice.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity @Table(name = "complaint_responses")
@Getter @Setter @NoArgsConstructor
public class ComplaintResponse {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "complaint_id") private Complaint complaint;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "responder_id") private User responder;
    @Column(name = "response_message", nullable = false, columnDefinition = "TEXT") private String responseMessage;
    @Column(name = "created_at") private LocalDateTime createdAt;

    @PrePersist void onCreate() { createdAt = LocalDateTime.now(); }
}
