package com.campussync.scheduler;

import com.campussync.entity.ExaminationSession;
import com.campussync.enums.ExamSessionStatus;
import com.campussync.repository.ExaminationSessionRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class ExaminationSessionScheduler {

    private final ExaminationSessionRepository sessionRepository;

    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void closeExpiredExaminationSessions() {

        LocalDate today = LocalDate.now();

        List<ExaminationSession> sessions =
                sessionRepository.findByStatusOrderByFormStartDateAsc(
                        ExamSessionStatus.OPEN
                );

        List<ExaminationSession> expiredSessions = new ArrayList<>();

        for (ExaminationSession session : sessions) {

            LocalDate finalDeadline = session.getLateEndDate() != null
                    ? session.getLateEndDate()
                    : session.getFormEndDate();

            if (today.isAfter(finalDeadline)) {

                session.setStatus(ExamSessionStatus.CLOSED);
                expiredSessions.add(session);

                log.info(
                        "Automatically closed examination session: {}",
                        session.getExaminationSessionId()
                );
            }
        }

        if (!expiredSessions.isEmpty()) {
            sessionRepository.saveAll(expiredSessions);
        }
    }
}
