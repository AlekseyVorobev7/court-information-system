package com.example.court.repository;
import com.example.court.model.Hearing; import org.springframework.data.jpa.repository.JpaRepository; import java.util.List;
public interface HearingRepository extends JpaRepository<Hearing,Long> { List<Hearing> findByCourtCaseIdOrderByStartsAtDesc(Long id); void deleteByCourtCaseId(Long id);
 List<Hearing> findByStartsAtGreaterThanEqualAndStartsAtLessThanOrderByStartsAtAsc(java.time.LocalDateTime from, java.time.LocalDateTime to); }
