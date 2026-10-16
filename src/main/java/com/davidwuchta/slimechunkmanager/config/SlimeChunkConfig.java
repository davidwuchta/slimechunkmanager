package com.davidwuchta.slimechunkmanager.config;

import me.shedaniel.autoconfig.ConfigData;
import me.shedaniel.autoconfig.annotation.Config;
import me.shedaniel.autoconfig.annotation.ConfigEntry;

@Config(name = "slimechunkmanager")
public class SlimeChunkConfig implements ConfigData {

    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.BoundedDiscrete(min = 1, max = 32)
    public int renderDistance = 10;

    @ConfigEntry.Gui.Tooltip
    public boolean renderThroughWalls = false;

    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.BoundedDiscrete(min = 1, max = 10)
    public int borderWidth = 3;

    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.BoundedDiscrete(min = 1, max = 10)
    public int gridWidth = 1;

    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.ColorPicker(allowAlpha = true)
    public int enabledBorderColor = 0xFF00FF00; // Original: ARGB.color(255, 0, 255, 0)

    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.ColorPicker(allowAlpha = true)
    public int enabledGridColor = 0xFF00C800; // Original: ARGB.color(160, 0, 200, 0)

    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.ColorPicker(allowAlpha = true)
    public int disabledBorderColor = 0xFFFF0064; // Original: ARGB.color(255, 255, 0, 100)

    @ConfigEntry.Gui.Tooltip
    @ConfigEntry.ColorPicker(allowAlpha = true)
    public int disabledGridColor = 0xFFC80064; // Original: ARGB.color(160, 200, 0, 100)

}
