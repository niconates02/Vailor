package com.vailor.guide.infrastructure;

import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.vailor.guide.domain.Chapter;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.network.chat.Component;

/** {@code /guide <chapter>}, for everybody. */
public final class GuideCommand {
	private static final DynamicCommandExceptionType NO_CHAPTER =
			new DynamicCommandExceptionType(name -> Component.translatable("commands.vailor_guide.no_chapter", name));

	private GuideCommand() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, context, environment) -> dispatcher.register(Commands.literal("guide")
				.then(Commands.argument("chapter", StringArgument.word())
						.suggests(SuggestionProviders.serverOnly((server, c, builder) ->
								SuggestionContext.suggest(Library.book().chapters().stream().map(Chapter::id), builder)))
						.executes(c -> {
							String chapter = StringArgument.getString(c, "chapter");
							if (Library.book().find(chapter).isEmpty()) {
								throw NO_CHAPTER.create(chapter);
							}
							OpenBook.send(c.getSource().getPlayerOrException(), chapter);
							return 1;
						}))));
	}
}
