package dev.nextboard;

import java.lang.reflect.Field;

final class Reflect {
    static Field field(Class<?> c, String name) throws NoSuchFieldException { Field f = c.getDeclaredField(name); f.setAccessible(true); return f; }
    static Object get(Class<?> c, String name, Object of) throws ReflectiveOperationException { return field(c, name).get(of); }
}
