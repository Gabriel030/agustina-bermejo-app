package com.red_escuela.backend.notification.invitation.specialist;

import com.red_escuela.backend.identity.api.IssuedStudentTemporaryCredentials;
import com.red_escuela.backend.identity.api.TemporaryCredentialsIssuer;
import com.red_escuela.backend.notification.invitation.domain.InvitationTemporaryPasswordValidity;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class InvitationTemporaryCredentialsRequester {

    private final TemporaryCredentialsIssuer temporaryCredentialsIssuer;
    private final TransactionTemplate isolatedTransaction;

    public InvitationTemporaryCredentialsRequester(TemporaryCredentialsIssuer temporaryCredentialsIssuer,
                                                   PlatformTransactionManager transactionManager) {
        this.temporaryCredentialsIssuer = temporaryCredentialsIssuer;
        this.isolatedTransaction = new TransactionTemplate(transactionManager);
        this.isolatedTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public IssuedStudentTemporaryCredentials requestTemporaryCredentials(Long personId, InvitationTemporaryPasswordValidity validity) {
        return isolatedTransaction.execute(status ->
                temporaryCredentialsIssuer.issueStudentTemporaryCredentials(personId, validity.asDuration()));
    }
}
