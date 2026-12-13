package ru.coursework.gameselector.entity.base;

import org.hibernate.proxy.HibernateProxy;

/** Сравнивает сущности по типу и присвоенному идентификатору с учётом прокси Hibernate. */
public abstract class PersistentEntity<ID> {

    public abstract ID getId();

    private static Class<?> persistentClass(Object entity) {
        return entity instanceof HibernateProxy proxy
                ? proxy.getHibernateLazyInitializer().getPersistentClass()
                : entity.getClass();
    }

    @Override
    public final boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (other == null || persistentClass(this) != persistentClass(other)) {
            return false;
        }
        PersistentEntity<?> entity = (PersistentEntity<?>) other;
        return getId() != null && getId().equals(entity.getId());
    }

    @Override
    public final int hashCode() {
        return persistentClass(this).hashCode();
    }
}
