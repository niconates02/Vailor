package com.vailor.kingdom.client;

import com.vailor.kingdom.domain.person.Looks;
import com.vailor.kingdom.infrastructure.person.Settler;
import java.util.List;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.network.chat.Component;

final class SettlerRenderState extends HumanoidRenderState {
	Looks looks = Looks.PLAIN;
	String post = "";
	/** The realm's colour, or nothing for a stranger. */
	String colour = "";
	String rank = "";
	Settler.Posture posture = Settler.Posture.UPRIGHT;
	List<Component> speech = List.of();
	/** Whether the realm has a banner, and the banner itself for those who carry it. */
	boolean hasBanner;
	final ItemStackRenderState banner = new ItemStackRenderState();

	boolean isLying() {
		return posture == Settler.Posture.HURT || posture == Settler.Posture.DOZING;
	}
}
