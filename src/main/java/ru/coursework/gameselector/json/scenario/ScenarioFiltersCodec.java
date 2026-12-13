package ru.coursework.gameselector.json.scenario;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import ru.coursework.gameselector.dto.scenario.ScenarioFilters;

/** Преобразует фильтры сценария в JSON для хранения и восстанавливает их при чтении. */
@Component
public class ScenarioFiltersCodec {
    private final ObjectMapper json;

    public ScenarioFiltersCodec(ObjectMapper json) {
        this.json = json;
    }

    public ScenarioFilters decode(JsonNode filters) {
        return json.convertValue(filters, ScenarioFilters.class);
    }

    public JsonNode encode(ScenarioFilters filters) {
        try {
            // Use the same numeric node types as a JSONB reload (e.g. small genre IDs are IntNode).
            // valueToTree on Set<Long> creates LongNode and causes spurious Hibernate dirty/version updates.
            return json.readTree(json.writeValueAsString(filters));
        } catch (JsonProcessingException error) {
            throw new IllegalStateException("Cannot encode validated scenario filters", error);
        }
    }
}
