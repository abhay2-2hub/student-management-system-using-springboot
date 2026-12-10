package com.sms.repository;

import com.sms.domain.entity.SessionYear;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SessionYearRepository extends JpaRepository<SessionYear, Long> {

    List<SessionYear> findAllByOrderBySessionStartYearDesc();
}
