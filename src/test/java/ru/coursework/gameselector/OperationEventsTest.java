package ru.coursework.gameselector;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;
import ru.coursework.gameselector.enums.selection.SelectionStatus;
import ru.coursework.gameselector.event.CatalogGameUpdated;
import ru.coursework.gameselector.event.SelectionCalculated;
import ru.coursework.gameselector.listener.CatalogOperationLog;
import ru.coursework.gameselector.listener.SelectionOperationLog;

@SpringJUnitConfig(OperationEventsTest.Config.class)
@ExtendWith(OutputCaptureExtension.class)
class OperationEventsTest {
    @Autowired ApplicationEventPublisher events;
    @Autowired PlatformTransactionManager transactions;

    @Test
    void eventsAreObservedOnlyAfterSuccessfulCommit(CapturedOutput output) {
        var resultId = UUID.randomUUID();
        new TransactionTemplate(transactions)
                .executeWithoutResult(status -> {
                    events.publishEvent(new SelectionCalculated(resultId, SelectionStatus.SUCCESS, 26));
                    events.publishEvent(new CatalogGameUpdated(900005, "UPDATE"));
                    assertThat(output).doesNotContain(resultId.toString(), "event=CatalogGameUpdated");
                });
        assertThat(output)
                .contains(
                        "event=SelectionCalculated",
                        resultId.toString(),
                        "status=SUCCESS rankedCount=26",
                        "event=CatalogGameUpdated gameId=900005 operation=UPDATE");
    }

    @Test
    void rollbackAndNonTransactionalPublicationDoNotClaimCommittedOperations(CapturedOutput output) {
        new TransactionTemplate(transactions)
                .executeWithoutResult(status -> {
                    events.publishEvent(new CatalogGameUpdated(12345, "DELETE"));
                    status.setRollbackOnly();
                });
        events.publishEvent(new SelectionCalculated(UUID.randomUUID(), SelectionStatus.SUCCESS, 1));
        assertThat(output).doesNotContain("event=CatalogGameUpdated", "event=SelectionCalculated");
    }

    @Configuration
    @EnableTransactionManagement
    @Import({CatalogOperationLog.class, SelectionOperationLog.class})
    static class Config {
        @Bean
        PlatformTransactionManager transactionManager() {
            // Real Spring synchronization lifecycle; no database needed for listener semantics.
            return new AbstractPlatformTransactionManager() {
                @Override
                protected Object doGetTransaction() {
                    return new Object();
                }

                @Override
                protected void doBegin(Object transaction, TransactionDefinition definition) {}

                @Override
                protected void doCommit(DefaultTransactionStatus status) {}

                @Override
                protected void doRollback(DefaultTransactionStatus status) {}
            };
        }
    }
}
