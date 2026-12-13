package ru.coursework.gameselector.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.coursework.gameselector.service.scenario.CriterionScalePolicy;
import ru.coursework.gameselector.validation.scenario.CriterionRules;

/** Создаёт компоненты проверки целей и выбора масштабов нормирования. */
@Configuration(proxyBeanMethods = false)
class ScenarioPolicyConfiguration {
    @Bean
    CriterionRules criterionRules(Clock clock) {
        return new CriterionRules(clock);
    }

    @Bean
    CriterionScalePolicy criterionScalePolicy(CriterionRules rules) {
        return new CriterionScalePolicy(rules);
    }
}
