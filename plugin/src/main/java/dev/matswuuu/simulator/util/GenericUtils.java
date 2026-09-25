package dev.matswuuu.simulator.util;

import lombok.experimental.UtilityClass;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;

@UtilityClass
public class GenericUtils {

    public boolean match(Class<?> clazz,
                         Type[] typeArguments,
                         Object... args) {
        if (typeArguments.length != args.length) {
            throw new IllegalStateException("Cannot determine type of %s".formatted(clazz));
        }

        for (int i = 0; i < args.length; i++) {
            Type type = typeArguments[i];
            Object arg = args[i];
            if (arg == null) continue;

            Class<?> expectedType;
            if (type instanceof Class<?> c) {
                expectedType = c;
            } else if (type instanceof ParameterizedType pt && pt.getRawType() instanceof Class<?> c) {
                expectedType = c;
            } else {
                throw new IllegalStateException("Cannot determine type of argument %s for %s".formatted(i, clazz));
            }

            if (!expectedType.isAssignableFrom(arg.getClass())) {
                return false;
            }
        }

        return true;
    }

    public boolean matchByGenericInterface(Class<?> clazz, Object... args) {
        return match(clazz, getTypeArguments(clazz), args);
    }

    public boolean matchByGenericSuperClass(Class<?> clazz, Object... args) {
        Type superType = clazz.getGenericSuperclass();
        if (!(superType instanceof ParameterizedType parameterized)) {
            throw new IllegalStateException("Cannot determine type of %s".formatted(clazz));
        }
        return match(clazz, parameterized.getActualTypeArguments(), args);
    }

    public Type[] getTypeArguments(Class<?> clazz) {
        for (Type type : clazz.getGenericInterfaces()) {
            if (type instanceof ParameterizedType parameterized) {
                return parameterized.getActualTypeArguments();
            }
        }

        throw new IllegalStateException("Cannot determine type of %s".formatted(clazz));
    }

    public Type[] getAnyTypeArguments(Class<?> clazz) {
        Class<?> current = clazz;
        while (current != null) {
            Type superType = current.getGenericSuperclass();
            if (superType instanceof ParameterizedType parameterized) {
                return parameterized.getActualTypeArguments();
            }
            for (Type iface : current.getGenericInterfaces()) {
                if (iface instanceof ParameterizedType parameterized) {
                    return parameterized.getActualTypeArguments();
                }
            }
            current = current.getSuperclass();
        }
        throw new IllegalStateException("Cannot determine type of %s".formatted(clazz));
    }

    public static int inheritanceDistance(Class<?> from, Class<?> to) {
        if (from.equals(to)) {
            return 0;
        }

        if (to.isInterface()) {
            // Simple fallback for interfaces.
            return interfaceDistance(from, to, 1);
        }

        int distance = 0;
        Class<?> current = from;

        while (current != null) {
            if (current.equals(to)) {
                return distance;
            }

            current = current.getSuperclass();
            distance++;
        }

        return Integer.MAX_VALUE;
    }

    public static int interfaceDistance(Class<?> type, Class<?> target, int distance) {
        if (type.equals(target)) {
            return distance;
        }

        for (Class<?> iface : type.getInterfaces()) {
            if (iface.equals(target)) {
                return distance;
            }

            int result = interfaceDistance(iface, target, distance + 1);
            if (result != Integer.MAX_VALUE) {
                return result;
            }
        }

        Class<?> superclass = type.getSuperclass();
        return superclass != null
                ? interfaceDistance(superclass, target, distance + 1)
                : Integer.MAX_VALUE;
    }

}
