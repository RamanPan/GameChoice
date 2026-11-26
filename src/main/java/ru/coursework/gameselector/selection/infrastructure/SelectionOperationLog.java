package ru.coursework.gameselector.selection.infrastructure;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import ru.coursework.gameselector.selection.domain.SelectionCalculated;

@Component
public class SelectionOperationLog {
    private static final Logger LOG = LoggerFactory.getLogger(SelectionOperationLog.class);

    @TransactionalEventListener
    public void committed(SelectionCalculated event) {
        LOG.info("event=SelectionCalculated resultId={} status={} rankedCount={}",
                event.resultId(), event.status(), event.rankedCount());
    }
}
