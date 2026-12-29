package com.mcremix.client;

import java.nio.file.Path;

import com.mcremix.McRemix;
import com.mcremix.energistics.Energistics;

import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.resource.PathPackResources;

/**
 * What Applied Energistics says about itself that isn't so here (0.165.0): a few of its lines in JEI, on where its quartz
 * comes from. (Its guide was laid over here too until 0.166.0, when it went.) They are in resourcepacks/energistics, a
 * resource pack laid over every mod's own files, as Forge reads two mods' files of one name in no order that puts this
 * mod's words on top. It is always on where that mod is, and in no list a player sees.
 */
public final class EnergisticsPack {
	/** Where it is in this mod's jar. */
	public static final String FOLDER = "resourcepacks/energistics";

	private EnergisticsPack() {}

	public static void add(AddPackFindersEvent event) {
		if (event.getPackType() != PackType.CLIENT_RESOURCES || !Energistics.there())
			return;
		Path folder = ModList.get().getModFileById(McRemix.ID).getFile().findResource("resourcepacks", "energistics");
		event.addRepositorySource(packs -> {
			Pack pack = Pack.readMetaAndCreate(McRemix.ID + ":energistics",
				Component.literal("Applied Energistics, as Esoterra: Core has it"), true,
				id -> new PathPackResources(id, true, folder) {
					@Override
					public boolean isHidden() {
						return true;
					}
				}, PackType.CLIENT_RESOURCES, Pack.Position.TOP, PackSource.BUILT_IN);
			if (pack != null)
				packs.accept(pack);
		});
	}
}
