package com.sms.repository;

import com.sms.domain.entity.Course;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseRepository extends JpaRepository<Course, Long> {

    Optional<Course> findByCourseNameIgnoreCase(String courseName);

    boolean existsByCourseNameIgnoreCase(String courseName);

    boolean existsByCourseNameIgnoreCaseAndIdNot(String courseName, Long id);

    List<Course> findAllByOrderByIdDesc();
}
