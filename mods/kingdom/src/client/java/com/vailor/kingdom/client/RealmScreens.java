package com.vailor.kingdom.client;

import com.vailor.kingdom.infrastructure.ui.ScreenPayload;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.dialog.DialogConnectionAccess;
import net.minecraft.client.gui.screens.dialog.DialogScreen;
import net.minecraft.client.gui.screens.dialog.MultiButtonDialogScreen;
import net.minecraft.client.gui.screens.dialog.SimpleDialogScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.Holder;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.ServerLinks;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.NoticeDialog;
import org.jspecify.annotations.Nullable;

/**
 * Shows the realm's own screens. They are the game's dialogs without the button that warns of a
 * server's: the dialogs of servers and other mods do not come this way and keep theirs.
 */
final class RealmScreens {
	private RealmScreens() {
	}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(ScreenPayload.TYPE, (payload, context) -> show(context.client(), payload.dialog()));
	}

	private static void show(Minecraft minecraft, Holder<Dialog> dialog) {
		ClientPacketListener connection = minecraft.getConnection();
		if (connection == null) {
			return;
		}
		Screen now = minecraft.gui.screen();
		Screen previous = now instanceof DialogScreen<?> open ? open.previousScreen() : now;
		var access = new Access(connection);
		switch (dialog.value()) {
			case MultiActionDialog choices -> minecraft.gui.setScreen(new Choices(previous, choices, access));
			case NoticeDialog notice -> minecraft.gui.setScreen(new Notice(previous, notice, access));
			default -> connection.showDialog(dialog, now);
		}
	}

	private static final class Choices extends MultiButtonDialogScreen {
		Choices(@Nullable Screen previous, MultiActionDialog dialog, DialogConnectionAccess access) {
			super(previous, dialog, access);
		}

		@Override
		protected LayoutElement createTitleWithWarningButton() {
			return new StringWidget(title, font);
		}

		@Override
		protected void repositionElements() {
			warning(children()).ifPresent(this::removeWidget);
			super.repositionElements();
		}

		@Override
		protected void makeSureWarningButtonIsInBounds() {
		}
	}

	private static final class Notice extends SimpleDialogScreen<NoticeDialog> {
		Notice(@Nullable Screen previous, NoticeDialog dialog, DialogConnectionAccess access) {
			super(previous, dialog, access);
		}

		@Override
		protected LayoutElement createTitleWithWarningButton() {
			return new StringWidget(title, font);
		}

		@Override
		protected void repositionElements() {
			warning(children()).ifPresent(this::removeWidget);
			super.repositionElements();
		}

		@Override
		protected void makeSureWarningButtonIsInBounds() {
		}
	}

	/** The warning is the only picture button on a dialog. It is there once, from the moment the screen is made. */
	private static Optional<? extends GuiEventListener> warning(List<? extends GuiEventListener> widgets) {
		return widgets.stream().filter(ImageButton.class::isInstance).findFirst();
	}

	/** What the buttons of our screens can do: run {@code /realm}. */
	private record Access(ClientPacketListener connection) implements DialogConnectionAccess {
		@Override
		public void disconnect(Component message) {
			connection.getConnection().disconnect(message);
		}

		@Override
		public void runCommand(String command, @Nullable Screen next) {
			connection.sendUnattendedCommand(command, next);
		}

		@Override
		public void openDialog(Holder<Dialog> dialog, @Nullable Screen now) {
			connection.showDialog(dialog, now);
		}

		@Override
		public void sendCustomAction(Identifier id, Optional<Tag> payload) {
		}

		@Override
		public ServerLinks serverLinks() {
			return ServerLinks.EMPTY;
		}
	}
}
