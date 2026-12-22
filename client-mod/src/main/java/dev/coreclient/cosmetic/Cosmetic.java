package dev.coreclient.cosmetic;

import java.util.ArrayList;
import java.util.List;

/** Every cosmetic, grouped by the slot it uses. One cosmetic per slot can be worn at a time. */
public enum Cosmetic {
	// head
	HALO(Slot.HEAD, "Halo", "Glowing ring that floats and spins"),
	CROWN(Slot.HEAD, "Crown", "Spiked crown with gems"),
	HORNS(Slot.HEAD, "Horns", "Curved horns, dark to accent"),
	EARS(Slot.HEAD, "Cat ears", "Pointy ears with inner colour"),
	HEADBAND(Slot.HEAD, "Headband", "Band with a waving knot"),
	// back
	WINGS(Slot.BACK, "Wings", "Feathered wings that flap"),
	CAPE(Slot.BACK, "Core cape", "Gradient cape with the Core logo"),
	BACKPACK(Slot.BACK, "Backpack", "Pack with straps and buckle"),
	// aura
	ORBIT(Slot.AURA, "Orbit shards", "Glowing shards circle you"),
	// trail
	SPARKLE(Slot.TRAIL, "Sparkle trail", "Sparkles where you walk"),
	EMBERS(Slot.TRAIL, "Ember trail", "Rising embers in your colours");

	public enum Slot {
		HEAD("Head"), BACK("Back"), AURA("Aura"), TRAIL("Trail");
		public final String title;
		Slot(String title) { this.title = title; }
	}

	public final Slot slot;
	public final String title;
	public final String desc;
	/** For 3D-model cosmetics (made with Meshy): the model id in assets/core-client/models. */
	public final String mesh;

	Cosmetic(Slot slot, String title, String desc) {
		this(slot, title, desc, null);
	}

	Cosmetic(Slot slot, String title, String desc, String mesh) {
		this.slot = slot;
		this.title = title;
		this.desc = desc;
		this.mesh = mesh;
	}

	public static List<Cosmetic> inSlot(Slot slot) {
		List<Cosmetic> out = new ArrayList<>();
		for (Cosmetic c : values()) if (c.slot == slot) out.add(c);
		return out;
	}

	public static Cosmetic byName(String name) {
		if (name == null || name.isEmpty()) return null;
		try {
			return valueOf(name);
		} catch (IllegalArgumentException e) {
			return null;
		}
	}
}
