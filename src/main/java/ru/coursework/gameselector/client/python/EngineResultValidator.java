package ru.coursework.gameselector.client.python;

import java.util.*;
import ru.coursework.gameselector.exception.SelectionEngineException;
import ru.coursework.gameselector.exception.SelectionEngineException.Reason;

/** Сверяет ответ Python с запросом и проверяет согласованность оценок перед сохранением результата. */
final class EngineResultValidator {
    private EngineResultValidator() {}

    private static void require(boolean valid) {
        if (!valid) {
            throw new SelectionEngineException(Reason.OUTPUT);
        }
    }

    private static boolean number(Double value) {
        return value != null && Double.isFinite(value) && value >= 0;
    }

    /**
     * Сверяет состав и порядок рейтинга, победителя, веса и исходные значения. Проверяет максимум и сумму
     * по возвращённым отклонениям с допуском на погрешность суммирования. Формулу отклонения повторно не
     * вычисляет.
     *
     * @param request данные, отправленные модулю
     * @param result разобранный ответ Python
     * @throws SelectionEngineException если ответ нарушает контракт расчёта
     */
    static void validate(EngineRequest request, EngineResult result) {
        require(
                result.status() != null
                        && result.ranking() != null
                        && result.excludedCount() != null
                        && result.excludedCount() >= 0
                        && result.excludedCount() == request.excludedCount()
                        && result.error() == null);
        if (request.candidates().isEmpty()) {
            require(
                    result.status() == EngineResult.Status.NO_ALTERNATIVES
                            && result.ranking().isEmpty()
                            && result.selectedGameId() == null);
            return;
        }
        require(
                result.status() == EngineResult.Status.SUCCESS
                        && result.ranking().size() == request.candidates().size());
        Map<Long, EngineRequest.Candidate> expected = new HashMap<>();
        request.candidates().forEach(candidate -> expected.put(candidate.gameId(), candidate));
        require(expected.size() == request.candidates().size());
        EngineResult.Item previous = null;
        var comparator =
                Comparator.comparing(EngineResult.Item::maxDeviation)
                        .thenComparing(EngineResult.Item::sumDeviation)
                        .thenComparing(EngineResult.Item::gameId);
        for (var item : result.ranking()) {
            require(item.gameId() != null);
            var candidate = expected.remove(item.gameId());
            require(
                    candidate != null
                            && number(item.maxDeviation())
                            && number(item.sumDeviation())
                            && item.sumDeviation() >= item.maxDeviation()
                            && item.deviationsByCriterion() != null);
            Set<ru.coursework.gameselector.enums.scenario.CriterionCode> codes = new HashSet<>();
            for (var goal : request.criterionGoals()) {
                codes.add(goal.code());
                var value = item.deviationsByCriterion().get(goal.code());
                require(
                        value != null
                                && number(value.actual())
                                && number(value.rawDeviation())
                                && number(value.scale())
                                && value.scale() > 0
                                && number(value.weightedDeviation())
                                && value.weight() != null
                                && value.weight() == goal.weight()
                                && value.scale() == goal.scale().doubleValue()
                                && candidate.values().get(goal.code()) != null
                                && value.actual() == candidate.values().get(goal.code()).doubleValue());
            }
            require(item.deviationsByCriterion().keySet().equals(codes));
            double max =
                    item.deviationsByCriterion().values().stream()
                            .mapToDouble(EngineResult.Deviation::weightedDeviation)
                            .max()
                            .orElseThrow();
            require(Double.compare(max, item.maxDeviation()) == 0);
            double sum =
                    item.deviationsByCriterion().values().stream()
                            .mapToDouble(EngineResult.Deviation::weightedDeviation)
                            .sum();
            // Validate the returned aggregate, not the GP formula; tolerate only floating-point summation ULPs.
            require(
                    Double.isFinite(sum)
                            && Math.abs(sum - item.sumDeviation()) <= Math.ulp(item.sumDeviation()) * codes.size());
            if (previous != null) {
                require(comparator.compare(previous, item) < 0);
            }
            previous = item;
        }
        require(expected.isEmpty() && Objects.equals(result.selectedGameId(), result.ranking().getFirst().gameId()));
    }
}
