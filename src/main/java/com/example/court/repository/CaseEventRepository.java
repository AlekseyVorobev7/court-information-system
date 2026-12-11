package com.example.court.repository;
import com.example.court.model.CaseEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface CaseEventRepository extends JpaRepository<CaseEvent,Long> {
 List<CaseEvent> findByCourtCaseIdOrderByOccurredAtDescIdDesc(Long id);
 void deleteByCourtCaseId(Long id);
}
