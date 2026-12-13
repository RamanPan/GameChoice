package ru.coursework.gameselector.repository.specification;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;
import ru.coursework.gameselector.entity.catalog.GameEntity;
import ru.coursework.gameselector.model.catalog.CatalogQuery;

/** Строит условия выборки и порядок сортировки игр по параметрам каталога. */
public final class GameSpecifications {
    private GameSpecifications() {}

    /**
     * Формирует условия поиска и сортировку для запроса к каталогу.
     *
     * @param input параметры поиска и порядок отображения игр
     * @return спецификация Spring Data JPA для выборки игр
     */
    public static Specification<GameEntity> matching(CatalogQuery input) {
        return (root, query, cb) -> {
            List<Predicate> filters = new ArrayList<>();
            if (!input.q().isEmpty()) {
                String pattern = "%" + escape(input.q().toLowerCase(java.util.Locale.ROOT)) + "%";
                filters.add(
                        cb.or(
                                cb.like(cb.lower(root.get("title")), pattern, '\\'),
                                cb.like(cb.lower(root.get("description")), pattern, '\\')));
            }
            if (!input.genreIds().isEmpty()) {
                filters.add(exists(root, query, cb, "genres", "id", input.genreIds()));
            }
            if (!input.platforms().isEmpty()) {
                filters.add(exists(root, query, cb, "platforms", null, input.platforms()));
            }
            if (!input.languages().isEmpty()) {
                filters.add(exists(root, query, cb, "languages", null, input.languages()));
            }
            if (input.yearFrom() != null) {
                filters.add(cb.greaterThanOrEqualTo(root.get("releaseYear"), input.yearFrom()));
            }
            if (input.yearTo() != null) {
                filters.add(cb.lessThanOrEqualTo(root.get("releaseYear"), input.yearTo()));
            }
            if (input.priceFrom() != null) {
                filters.add(cb.greaterThanOrEqualTo(root.get("priceRub"), input.priceFrom()));
            }
            if (input.priceTo() != null) {
                filters.add(cb.lessThanOrEqualTo(root.get("priceRub"), input.priceTo()));
            }
            // Only the root SELECT is ordered; COUNT has no collection joins or ordering.
            if (query.getResultType() != Long.class && query.getResultType() != long.class) {
                List<Order> order = new ArrayList<>();
                input.sort()
                        .forEach(sort -> {
                            Expression<?> value =
                                    sort.field().equals("title") ? cb.lower(root.get("title")) : root.get(sort.field());
                            if (sort.field().equals("playerRating") || sort.field().equals("criticRating")) {
                                order.add(cb.asc(cb.selectCase().when(cb.isNull(value), 1).otherwise(0)));
                            }
                            order.add(sort.direction().isAscending() ? cb.asc(value) : cb.desc(value));
                        });
                query.orderBy(order);
            }
            return cb.and(filters.toArray(Predicate[]::new));
        };
    }

    private static Predicate exists(
            Root<GameEntity> root,
            CriteriaQuery<?> query,
            CriteriaBuilder cb,
            String association,
            String property,
            Collection<?> values) {
        var subquery = query.subquery(Integer.class);
        Root<GameEntity> candidate = subquery.from(GameEntity.class);
        var joined = candidate.join(association);
        Expression<?> value = property == null ? joined : joined.get(property);
        subquery.select(cb.literal(1)).where(cb.equal(candidate.get("id"), root.get("id")), value.in(values));
        return cb.exists(subquery);
    }

    private static String escape(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
