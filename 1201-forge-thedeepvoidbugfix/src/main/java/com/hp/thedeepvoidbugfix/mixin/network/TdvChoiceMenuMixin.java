package com.hp.thedeepvoidbugfix.mixin.network;

import com.hp.thedeepvoidbugfix.helper.TdvChoiceMenu;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

@Pseudo
@Mixin(targets = {
        "net.sombrius.thedeepvoid.world.inventory.FirstChoiceMenu",
        "net.sombrius.thedeepvoid.world.inventory.SecondChoiceMenu",
        "net.sombrius.thedeepvoid.world.inventory.ThirdChoiceMenu"
}, remap = false)
public abstract class TdvChoiceMenuMixin implements TdvChoiceMenu {
    @Shadow(remap = false) @Final public Player entity;
    @Shadow(remap = false) @Final public Level world;
    @Shadow(remap = false) public int x;
    @Shadow(remap = false) public int y;
    @Shadow(remap = false) public int z;

    @Override
    public boolean tdvbugfix$matchesChoice(Player player, int x, int y, int z) {
        return player == this.entity && player.level() == world && this.x == x && this.y == y && this.z == z;
    }
}
