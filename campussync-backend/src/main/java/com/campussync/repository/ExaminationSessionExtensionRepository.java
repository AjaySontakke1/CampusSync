package com.campussync.repository;

import com.campussync.entity.ExaminationSession;
import com.campussync.entity.ExaminationSessionExtension;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExaminationSessionExtensionRepository
        extends JpaRepository<ExaminationSessionExtension, Long> {

    List<ExaminationSessionExtension>
    findByExaminationSessionOrderByExtendedAtAsc(
            ExaminationSession examinationSession
    );
}
