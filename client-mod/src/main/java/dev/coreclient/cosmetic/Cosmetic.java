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
	TOP_HAT(Slot.HEAD, "Top hat", "Tall hat with a coloured band"),
	WIZARD_HAT(Slot.HEAD, "Wizard hat", "Bent cone with little stars"),
	BEANIE(Slot.HEAD, "Beanie", "Knitted hat with a pom-pom"),
	ANTLERS(Slot.HEAD, "Antlers", "Branching antlers"),
	BUNNY_EARS(Slot.HEAD, "Bunny ears", "Tall floppy ears"),
	HEADPHONES(Slot.HEAD, "Headphones", "Over-ear headphones"),
	VISOR(Slot.HEAD, "Cyber visor", "Glowing visor with a scan line"),
	PROPELLER(Slot.HEAD, "Propeller cap", "The propeller spins"),
	// back
	WINGS(Slot.BACK, "Wings", "Feathered wings that flap"),
	CAPE(Slot.BACK, "Core cape", "Gradient cape with the Core logo"),
	BACKPACK(Slot.BACK, "Backpack", "Pack with straps and buckle"),
	DRAGON_WINGS(Slot.BACK, "Dragon wings", "Bat-style wings that beat"),
	BUTTERFLY(Slot.BACK, "Butterfly", "Fluttering butterfly wings"),
	SWORD(Slot.BACK, "Sword", "A sword slung across your back"),
	JETPACK(Slot.BACK, "Jetpack", "Twin tanks with live flames"),
	DEVIL_TAIL(Slot.BACK, "Devil tail", "Swaying tail with a spade tip"),
	FOX_TAIL(Slot.BACK, "Fox tail", "Big fluffy tail"),
	// aura
	ORBIT(Slot.AURA, "Orbit shards", "Glowing shards circle you"),
	CRYSTALS(Slot.AURA, "Crystals", "Floating crystals drift around you"),
	GYRO(Slot.AURA, "Gyro rings", "Two rings spin around you"),
	ORBS(Slot.AURA, "Spirit orbs", "Glowing orbs weave around you"),
	PET(Slot.AURA, "Cube pet", "A little cube buddy by your shoulder"),
	// trail
	SPARKLE(Slot.TRAIL, "Sparkle trail", "Sparkles where you walk"),
	EMBERS(Slot.TRAIL, "Ember trail", "Rising embers in your colours"),
	FLAMES(Slot.TRAIL, "Flames", "Small flames where you step"),
	HEARTS(Slot.TRAIL, "Hearts", "A heart now and then"),
	NOTES(Slot.TRAIL, "Music notes", "Notes in every colour"),
	SNOW(Slot.TRAIL, "Snow", "Snowflakes drift behind you"),
	SOUL_FIRE(Slot.TRAIL, "Soul fire", "Blue soul flames"),
	RUNES(Slot.TRAIL, "Enchant runes", "Glyphs swirl up from your feet"),
	// back, added later (kept last so the icon sheet order stays the same)
	IMAGE_CAPE(Slot.BACK, "Image cape", "Any picture as your cape");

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
