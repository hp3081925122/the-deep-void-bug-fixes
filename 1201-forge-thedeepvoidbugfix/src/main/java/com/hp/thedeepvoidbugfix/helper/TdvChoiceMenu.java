package com.hp.thedeepvoidbugfix.helper;

import net.minecraft.world.entity.player.Player;

/** 校验选择界面属于发包玩家，并且仍是打开时的世界与坐标。 */
public interface TdvChoiceMenu {
    boolean tdvbugfix$matchesChoice(Player player, int x, int y, int z);
}
