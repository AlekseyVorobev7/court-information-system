package com.example.court.repository;
import com.example.court.model.CasePhoto; import org.springframework.data.jpa.repository.JpaRepository; import java.util.List;
public interface CasePhotoRepository extends JpaRepository<CasePhoto,Long> { List<CasePhoto> findByCourtCaseId(Long id); void deleteByCourtCaseId(Long id); }
