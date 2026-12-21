package com.jdte.client;

import net.minecraft.client.renderer.Rect2i;

import java.util.List;

public interface MachineScreenAreaProvider {
    List<Rect2i> jdte$getMachineScreenAreas();
    List<Rect2i> jdte$getAutoIoConfigExtraAreas();
}