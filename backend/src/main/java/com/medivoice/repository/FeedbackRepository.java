package com.medivoice.repository;

import com.medivoice.entity.Feedback;
import org.springframework.data.jpa.repository.*;
import java.util.List;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {
    List<Feedback> findAllByOrderByCreatedAtDesc();

    @Query("select avg(f.rating) from Feedback f")
    Double averageRating();

    @Query("select d.departmentName, avg(f.rating), count(f) from Feedback f left join f.department d group by d.departmentName")
    List<Object[]> ratingByDepartment();
}
