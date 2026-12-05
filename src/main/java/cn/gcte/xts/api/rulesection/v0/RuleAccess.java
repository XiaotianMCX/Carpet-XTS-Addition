package cn.gcte.xts.api.rulesection.v0;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;

@SuppressWarnings("unused")
public interface RuleAccess {
    @Nullable Object getRuleValue(String rule);

    @NotNull Collection<String> rules();

    void setRuleValue(String rule, @Nullable Object value);

    void registerObserver(@NotNull Object key, @NotNull Observer observer);

    void unregisterObserver(@NotNull Object key);

    default <T> T getRuleValue(String rule, Class<T> type) {
        Object value = getRuleValue(rule);
        if (value == null) return null;
        if (!type.isInstance(value)) {
            throw new IllegalArgumentException("Rule value is not of type " + type.getName());
        }
        return type.cast(value);
    }

    default <T> T getRuleValue(String rule, Class<T> type, T defaultValue) {
        Object value = getRuleValue(rule);
        if (value == null) return defaultValue;
        if (!type.isInstance(value)) {
            throw new IllegalArgumentException("Rule value is not of type " + type.getName());
        }
        return type.cast(value);
    }

    interface Observer {
        void onRulesChanged(@NotNull RuleAccess ruleAccess, ChangeType type, @NotNull String rule, @Nullable Object oldValue, @Nullable Object newValue);
    }

    enum ChangeType {
        ADDED,
        REMOVED,
        UPDATED
    }
}
