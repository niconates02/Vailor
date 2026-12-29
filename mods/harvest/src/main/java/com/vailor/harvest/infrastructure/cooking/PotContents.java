package com.vailor.harvest.infrastructure.cooking;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/** What you see looking into a pot. */
public enum PotContents implements StringRepresentable {
	EMPTY, RAW, COOKED;

	@Override
	public String getSerializedName() {
		return name().toLowerCase(Locale.ROOT);
	}
}
