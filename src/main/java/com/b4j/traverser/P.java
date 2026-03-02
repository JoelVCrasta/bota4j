package com.b4j.traverser;

import com.b4j.core.Edge;
import com.b4j.core.Node;

import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;

public class P {
    public static Map<String, Object> getProps(Object obj) {
        if (obj instanceof Node) return ((Node) obj).getProperties();
        if (obj instanceof Edge) return ((Edge) obj).getProperties();
        return null;
    }

    public static <T> Predicate<T> eq(String key, Object value) {
        return obj -> {
            Map<String, Object> props = getProps(obj);
            return props != null && Objects.equals(props.get(key), value);
        };
    }

    public static <T> Predicate<T> gt(String key, Number value) {
        return obj -> {
            Map<String, Object> props = getProps(obj);
            if (props == null) return false;
            Object val = props.get(key);
            return (val instanceof Number) && ((Number) val).doubleValue() > value.doubleValue();
        };
    }

    public static <T> Predicate<T> lt(String key, Number value) {
        return obj -> {
            Map<String, Object> props = getProps(obj);
            if (props == null) return false;
            Object val = props.get(key);
            return (val instanceof Number) && ((Number) val).doubleValue() < value.doubleValue();
        };
    }

    public static <T> Predicate<T> gte(String key, Number value) {
        return obj -> {
            Map<String, Object> props = getProps(obj);
            if (props == null) return false;
            Object val = props.get(key);
            return (val instanceof Number) && ((Number) val).doubleValue() >= value.doubleValue();
        };
    }

    public static <T> Predicate<T> lte(String key, Number value) {
        return obj -> {
            Map<String, Object> props = getProps(obj);
            if (props == null) return false;
            Object val = props.get(key);
            return (val instanceof Number) && ((Number) val).doubleValue() <= value.doubleValue();
        };
    }
}
