package dev.coreclient.hud;

import dev.coreclient.ui.Theme;
import dev.coreclient.ui.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.List;

/** Worn armor and held item, each with remaining durability. */
public class ArmorModule extends HudModule {
	private static final EquipmentSlot[] SLOTS = {
			EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND
	};

	private final List<ItemStack> stacks = new ArrayList<>(5);

	public ArmorModule() {
		super("armor", "Armor", 0.006f, 0.62f);
	}

	@Override
	public boolean visible(MinecraftClient client, boolean editor) {
		return editor || client.player != null;
	}

	@Override
	public void render(DrawContext ctx, MinecraftClient client, float dt, boolean editor) {
		List<ItemStack> stacks = this.stacks;
		stacks.clear();
		if (client.player != null) {
			for (EquipmentSlot s : SLOTS) {
				ItemStack st = client.player.getEquippedStack(s);
				if (!st.isEmpty()) stacks.add(st);
			}
		}
		if (stacks.isEmpty() && editor) {
			stacks.add(new ItemStack(Items.DIAMOND_HELMET));
			stacks.add(new ItemStack(Items.DIAMOND_CHESTPLATE));
			stacks.add(new ItemStack(Items.DIAMOND_SWORD));
		}
		if (stacks.isEmpty()) {
			w = 0; h = 0;
			return;
		}

		int maxText = 0;
		for (ItemStack st : stacks) maxText = Math.max(maxText, Ui.width(label(st)));
		w = 4 + 16 + 4 + maxText + 5;
		h = 4 + stacks.size() * 18;
		Ui.round(ctx, x, y, w, h, Theme.hudBg());

		int iy = y + 3;
		for (ItemStack st : stacks) {
			ctx.drawItem(st, x + 4, iy);
			Ui.text(ctx, label(st), x + 24, iy + 4, color(st));
			iy += 18;
		}
	}

	private static String label(ItemStack st) {
		if (st.isDamageable()) return String.valueOf(st.getMaxDamage() - st.getDamage());
		return st.getCount() > 1 ? "x" + st.getCount() : "";
	}

	private static int color(ItemStack st) {
		if (!st.isDamageable() || st.getMaxDamage() <= 0) return Theme.TEXT;
		float f = (st.getMaxDamage() - st.getDamage()) / (float) st.getMaxDamage();
		if (f > 0.5f) return Theme.mix(0xFFFFD84D, 0xFF4DFFB0, (f - 0.5f) * 2f);
		return Theme.mix(0xFFFF4D5E, 0xFFFFD84D, f * 2f);
	}
}
