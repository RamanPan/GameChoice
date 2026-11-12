package ru.coursework.gameselector.scenario.application;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.coursework.gameselector.scenario.domain.CriterionRules;
import ru.coursework.gameselector.scenario.domain.CriterionScalePolicy;

@Configuration(proxyBeanMethods = false)
class ScenarioPolicyConfiguration {
    @Bean CriterionRules criterionRules(Clock clock) { return new CriterionRules(clock); }
    @Bean CriterionScalePolicy criterionScalePolicy(CriterionRules rules) { return new CriterionScalePolicy(rules); }
}
