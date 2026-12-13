package ru.coursework.gameselector.listener;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import ru.coursework.gameselector.event.SelectionCalculated;

/** Записывает в журнал итог подбора после фиксации транзакции. */
@Component
public class SelectionOperationLog {
    private static final Logger LOG = LoggerFactory.getLogger(SelectionOperationLog.class);

    @TransactionalEventListener
    public void committed(SelectionCalculated event) {
        LOG.info(
                "event=SelectionCalculated resultId={} status={} rankedCount={}",
                event.resultId(),
                event.status(),
                event.rankedCount());
    }
}
