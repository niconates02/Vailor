package com.vailor.kingdom.domain.mind;

import org.jspecify.annotations.Nullable;

/** @param notWorking why they are not at work, or null if they are */
public record Decision(Activity activity, Reason because, @Nullable Reason notWorking) {
}
