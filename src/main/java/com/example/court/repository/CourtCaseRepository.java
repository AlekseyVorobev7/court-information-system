package com.example.court.repository;
import com.example.court.model.CourtCase; import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
public interface CourtCaseRepository extends JpaRepository<CourtCase,Long>, JpaSpecificationExecutor<CourtCase> {}
