package com.campussync.listener;

import com.campussync.event.PasswordSetupEmailEvent;
import com.campussync.service.EmailService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
@Slf4j
public class PasswordSetupEmailListener {

    private final EmailService emailService;

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handlePasswordSetupEmail(
            PasswordSetupEmailEvent event) {

        try {
            emailService.sendPasswordSetupEmail(
                    event.email(),
                    event.token()
            );

            log.info(
                    "Password setup email processed for: {}",
                    event.email()
            );

        } catch (Exception ex) {
            log.error(
                    "Failed to process password setup email for: {}",
                    event.email(),
                    ex
            );
        }
    }
}
