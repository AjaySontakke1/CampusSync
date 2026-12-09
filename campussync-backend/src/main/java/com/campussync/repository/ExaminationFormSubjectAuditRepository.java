package com.campussync.repository;

import com.campussync.entity.ExaminationForm;
import com.campussync.entity.ExaminationFormSubjectAudit;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExaminationFormSubjectAuditRepository
        extends JpaRepository<ExaminationFormSubjectAudit, Long> {

    List<ExaminationFormSubjectAudit>
            findByExaminationFormOrderByPerformedAtDesc(
                    ExaminationForm examinationForm
            );
}
