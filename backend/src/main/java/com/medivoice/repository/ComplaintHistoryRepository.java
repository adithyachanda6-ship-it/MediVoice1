package com.medivoice.repository;

import com.medivoice.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ComplaintHistoryRepository extends JpaRepository<ComplaintHistory, Long> {
    List<ComplaintHistory> findByComplaintOrderByIdAsc(Complaint complaint);
}
