package dev.coreclient.emote;

import dev.coreclient.CoreClient;

import java.util.ArrayList;
import java.util.List;

/** The (up to) 8 emotes on the first page of the wheel. Stored as emote ids in the config. */
public final class Favorites {
	private Favorites() {}

	public static final int MAX = 8;

	public static List<Emote> get() {
		int[] ids = CoreClient.CONFIG.emoteFavorites;
		List<Emote> out = new ArrayList<>(MAX);
		if (ids == null) {
			for (int i = 0; i < MAX && i < Emote.ALL.size(); i++) out.add(Emote.ALL.get(i));
			return out;
		}
		for (int id : ids) {
			Emote e = Emote.byId(id);
			if (e != null && !out.contains(e) && out.size() < MAX) out.add(e);
		}
		return out;
	}

	public static boolean has(Emote e) {
		return get().contains(e);
	}

	/** Star or unstar. Returns false if the list is full and nothing changed. */
	public static boolean toggle(Emote e) {
		List<Emote> list = get();
		if (list.contains(e)) list.remove(e);
		else if (list.size() >= MAX) return false;
		else list.add(e);
		int[] ids = new int[list.size()];
		for (int i = 0; i < ids.length; i++) ids[i] = list.get(i).ordinal();
		CoreClient.CONFIG.emoteFavorites = ids;
		CoreClient.CONFIG.save();
		return true;
	}
}
