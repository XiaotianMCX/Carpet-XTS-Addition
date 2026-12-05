package cn.gcte.xts.api.rulesection.v0.impl;

import cn.gcte.xts.api.rulesection.v0.RuleAccess;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class SynchronizedRules implements RuleAccess {

    private final Map<String, Object> rules = new LinkedHashMap<>();
    private final Map<Object, Observer> observers = new IdentityHashMap<>();
    private final Object lock;

    public SynchronizedRules() { this.lock = this; }

    public SynchronizedRules(@NotNull Object lock) { this.lock = lock; }

    @Override
    @Nullable
    public Object getRuleValue(String rule) {
        synchronized (lock) { return rules.get(rule); }
    }

    @Override
    @NotNull
    public Collection<String> rules() {
        synchronized (lock) { return List.copyOf(rules.keySet()); }
    }

    @Override
    public void setRuleValue(String rule, @Nullable Object value) {
        ChangeType type;
        Object old;
        synchronized (lock) {
            if (!rules.containsKey(rule)) {
                rules.put(rule, value);
                notify(ChangeType.ADDED, rule, null, value);
                return;
            }
            old = rules.put(rule, value);
            if (Objects.equals(old, value)) return;
            type = ChangeType.UPDATED;
        }
        notify(type, rule, old, value);
    }

    public boolean removeRule(String rule) {
        Object old;
        synchronized (lock) {
            if (!rules.containsKey(rule)) return false;
            old = rules.remove(rule);
        }
        notify(ChangeType.REMOVED, rule, old, null);
        return true;
    }

    @Override
    public void registerObserver(@NotNull Object key, @NotNull Observer observer) {
        synchronized (lock) { observers.put(key, observer); }
    }

    @Override
    public void unregisterObserver(@NotNull Object key) {
        synchronized (lock) { observers.remove(key); }
    }

    private void notify(ChangeType type, String rule, @Nullable Object oldValue, @Nullable Object newValue) {
        List<Observer> snapshot;
        synchronized (lock) {
            if (observers.isEmpty()) return;
            snapshot = List.copyOf(observers.values());
        }
        for (Observer o : snapshot) {
            o.onRulesChanged(this, type, rule, oldValue, newValue);
        }
    }
}