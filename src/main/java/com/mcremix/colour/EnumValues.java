package com.mcremix.colour;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

/** Lengthens another mod's or the game's list of constants while it is being made ({@code DyeColorMixin}, {@code AEColorMixin}). */
public final class EnumValues {
	private EnumValues() {}

	/** Sets the enum's own array of its constants, which values() copies; found by type, as its name differs by mappings. */
	public static <E extends Enum<E>> void set(Class<E> type, E[] all) {
		try {
			Field unsafeField = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
			unsafeField.setAccessible(true);
			sun.misc.Unsafe unsafe = (sun.misc.Unsafe) unsafeField.get(null);
			for (Field f : type.getDeclaredFields()) {
				if (Modifier.isStatic(f.getModifiers()) && f.isSynthetic() && f.getType() == all.getClass()) {
					unsafe.putObjectVolatile(unsafe.staticFieldBase(f), unsafe.staticFieldOffset(f), all);
					return;
				}
			}
			throw new IllegalStateException(type.getSimpleName() + " has no array of its values");
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("Could not add Esoterra: Core's colours to " + type.getSimpleName(), e);
		}
	}
}
