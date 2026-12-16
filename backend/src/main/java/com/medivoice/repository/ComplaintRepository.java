package com.medivoice.repository;

import com.medivoice.entity.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;

public interface ComplaintRepository extends JpaRepository<Complaint, Long> {
    List<Complaint> findByPatientOrderByCreatedAtDesc(User patient);
    List<Complaint> findByAssignedToOrderByCreatedAtDesc(User staff);
    Optional<Complaint> findByTrackingId(String trackingId);
    boolean existsByTrackingId(String trackingId);

    @Query("""
        select c from Complaint c left join c.department d
        where (:status is null or c.status = :status)
          and (:category = '' or c.category = :category)
          and (:departmentId is null or d.id = :departmentId)
          and (lower(c.subject) like lower(concat('%', :q, '%'))
               or lower(c.trackingId) like lower(concat('%', :q, '%')))
        """)
    Page<Complaint> search(@Param("status") ComplaintStatus status, @Param("category") String category,
                           @Param("departmentId") Long departmentId, @Param("q") String q, Pageable pageable);

    @Query("select c.status, count(c) from Complaint c group by c.status")
    List<Object[]> countByStatus();

    @Query("select d.departmentName, count(c) from Complaint c left join c.department d group by d.departmentName")
    List<Object[]> countByDepartment();
}
