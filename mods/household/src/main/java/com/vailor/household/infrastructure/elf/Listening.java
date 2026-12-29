package com.vailor.household.infrastructure.elf;

import com.vailor.household.domain.elf.Wish;
import com.vailor.household.domain.talk.Request;
import com.vailor.household.infrastructure.ui.Words;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.server.level.ServerPlayer;

/** Elves hear their own names. */
public final class Listening {
	private static final double HEARS_WITHIN = 24;

	private Listening() {
	}

	public static void register() {
		ServerMessageEvents.CHAT_MESSAGE.register((message, sender, kind) -> hear(sender, message.signedContent()));
	}

	/** Something was said aloud. */
	public static void hear(ServerPlayer sender, String said) {
		for (Elf elf : sender.level().getEntitiesOfClass(Elf.class, sender.getBoundingBox().inflate(HEARS_WITHIN), elf -> elf.isAlive() && elf.wearsShackles() && elf.isOwnedBy(sender))) {
			Request.read(said, elf.getPlainTextName()).ifPresent(request -> obey(elf, sender, request));
		}
	}

	private static void obey(Elf elf, ServerPlayer sender, Request request) {
		String answer = switch (request.kind()) {
			case FOLLOW -> {
				elf.wish(Wish.FOLLOW);
				yield "follow";
			}
			case WAIT -> {
				elf.wish(Wish.WAIT);
				yield "wait";
			}
			case WORK -> {
				elf.wish(Wish.WORK);
				yield !elf.isHoused() ? "no_nook" : elf.isAbroad() ? "nook_far_off" : "work";
			}
			case PICK_UP, LEAVE_BE -> {
				elf.picksUp(request.kind() == Request.Kind.PICK_UP);
				yield elf.picksUp() ? "pick_up" : "leave_be";
			}
			case FETCH -> elf.fetch(request) ? "fetch" : "no_such_thing";
		};
		sender.sendOverlayMessage(Words.text("elf.says." + answer, elf.getName(), request.what()));
	}
}
