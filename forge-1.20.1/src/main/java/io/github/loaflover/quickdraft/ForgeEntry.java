package io.github.loaflover.quickdraft;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.fml.common.Mod;

@Mod("quickdraft")
public final class ForgeEntry {
    public ForgeEntry() {
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> Quickdraft.commands(e.getDispatcher()));
    }
}
