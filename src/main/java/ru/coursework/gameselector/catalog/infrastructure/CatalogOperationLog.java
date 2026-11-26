package ru.coursework.gameselector.catalog.infrastructure;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import ru.coursework.gameselector.catalog.domain.CatalogGameUpdated;

@Component
public class CatalogOperationLog {
    private static final Logger LOG = LoggerFactory.getLogger(CatalogOperationLog.class);

    @TransactionalEventListener
    public void committed(CatalogGameUpdated event) {
        LOG.info("event=CatalogGameUpdated gameId={} operation={}", event.gameId(), event.operation());
    }
}
