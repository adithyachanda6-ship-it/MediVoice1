package com.medivoice.repository;

import com.medivoice.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ComplaintResponseRepository extends JpaRepository<ComplaintResponse, Long> {
    List<ComplaintResponse> findByComplaintOrderByIdAsc(Complaint complaint);
}
