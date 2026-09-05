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

            if (arg == null || !expectedType.isAssignableFrom(arg.getClass())) {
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

    private Type[] getTypeArguments(Class<?> clazz) {
        for (Type type : clazz.getGenericInterfaces()) {
            if (type instanceof ParameterizedType parameterized) {
                return parameterized.getActualTypeArguments();
            }
        }

        throw new IllegalStateException("Cannot determine type of %s".formatted(clazz));
    }

}
