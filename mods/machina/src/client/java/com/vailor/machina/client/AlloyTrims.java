package com.vailor.machina.client;

import com.vailor.machina.MachinaMod;
import com.vailor.machina.domain.metal.Gear;
import com.vailor.machina.domain.metal.Metallurgy;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.client.renderer.item.ClientItem;
import net.minecraft.client.renderer.item.CompositeModel;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.SelectItemModel;
import net.minecraft.client.renderer.item.properties.select.TrimMaterialProperty;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.equipment.trim.TrimMaterial;

/**
 * Shows trims of our metals on the pictures of armor in the inventory. Every armor lists the trim materials it has a picture
 * for, so ours are added to the lists of all of them, vanilla's too: the armor itself with the trim over it.
 */
final class AlloyTrims {
	private static final List<String> PIECES = List.of("helmet", "chestplate", "leggings", "boots");

	private AlloyTrims() {
	}

	static void register() {
		ModelLoadingPlugin.register(plugin -> plugin.modifyItemModelOnLoad().register((item, context) -> {
			String path = context.itemId().getPath();
			Optional<String> piece = PIECES.stream().filter(path::endsWith).findFirst();
			if (item == null || piece.isEmpty() || !(item.model() instanceof SelectItemModel.Unbaked select) || select.fallback().isEmpty()
					|| !(select.unbakedSwitch().property() instanceof TrimMaterialProperty property)) {
				return item;
			}
			List<SelectItemModel.SwitchCase<ResourceKey<TrimMaterial>>> cases = new ArrayList<>();
			for (SelectItemModel.SwitchCase<?> one : select.unbakedSwitch().cases()) {
				List<ResourceKey<TrimMaterial>> materials = new ArrayList<>();
				one.values().forEach(value -> ((ResourceKey<?>) value).cast(Registries.TRIM_MATERIAL).ifPresent(materials::add));
				cases.add(new SelectItemModel.SwitchCase<>(materials, one.model()));
			}
			for (Gear metal : Metallurgy.GEAR) {
				// On armor of its own metal a trim is darker, or one would not see it.
				boolean own = context.itemId().equals(MachinaMod.id(metal.id() + "_" + piece.get()));
				Identifier trim = MachinaMod.id("item/trim/" + piece.get() + "_" + metal.id() + (own ? "_darker" : ""));
				ItemModel.Unbaked over = new CuboidItemModelWrapper.Unbaked(trim, Optional.empty(), List.of());
				cases.add(new SelectItemModel.SwitchCase<>(List.of(ResourceKey.create(Registries.TRIM_MATERIAL, MachinaMod.id(metal.id()))),
						new CompositeModel.Unbaked(List.of(select.fallback().get(), over), Optional.empty())));
			}
			return new ClientItem(new SelectItemModel.Unbaked(select.transformation(), new SelectItemModel.UnbakedSwitch<>(property, cases),
					select.fallback()), item.properties(), item.registrySwapper());
		}));
	}
}
