package io.github.loaflover.quickdraft;

import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@Mod("quickdraft")
public final class NeoForgeEntry {
    public NeoForgeEntry() {
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> Quickdraft.commands(e.getDispatcher()));
    }
}
