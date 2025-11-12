package es.celestial.celestialdungeons.iapi;

/**
 * Generic pair class for API
 */
public class APIPair<K, V> {

    private final K key;
    private final V value;

    public APIPair(K key, V value) {
        this.key = key;
        this.value = value;
    }

    public K getKey() {
        return key;
    }

    public V getValue() {
        return value;
    }

    @Override
    public String toString() {
        return "APIPair{key=" + key + ", value=" + value + "}";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;

        APIPair<?, ?> apiPair = (APIPair<?, ?>) o;

        if (key != null ? !key.equals(apiPair.key) : apiPair.key != null) return false;
        return value != null ? value.equals(apiPair.value) : apiPair.value == null;
    }

    @Override
    public int hashCode() {
        int result = key != null ? key.hashCode() : 0;
        result = 31 * result + (value != null ? value.hashCode() : 0);
        return result;
    }
}
