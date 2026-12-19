package xiaotianmcx.corelib.lazy;

import java.util.function.Supplier;

/**
 * A class that represents a lazily loaded value.
 * The value is only loaded when it is first accessed.
 * <p>
 * should be in xiaotianmcx-corelib
 * @param <V> the type of the value
 */

@SuppressWarnings("unused")
public class Lazy<V> {
    private V value;
    private final Supplier<V> loader;
    private boolean isLoaded = false;

    public Lazy(Supplier<V> loader) {
        this.loader = loader;
    }

    public void tryLoad() {
        if (!isLoaded) {
            value = loader.get();
            isLoaded = true;
        }
    }

    public V get() {
        tryLoad();
        return value;
    }

    public boolean isLoaded() {
        return isLoaded;
    }

    @Override
    public String toString() {
        return "Lazy@%d{isLoaded=%s, value=%s}".formatted(hashCode(), isLoaded, isLoaded ? value : "(not loaded)");
    }

    @Override
    public int hashCode() {
        if (loader instanceof LazyHashable lazyHashable) {
            return lazyHashable.lazyHashCode();
        }
        return super.hashCode();
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Lazy<?> other = (Lazy<?>) obj;
        return isLoaded == other.isLoaded && (isLoaded ? value.equals(other.value) : loader.equals(other.loader));
    }

    public interface LazyHashable {
        int lazyHashCode();
    }
}
