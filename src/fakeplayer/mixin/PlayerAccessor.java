package vexbot.fakeplayer.mixin;

import com.mojang.authlib.GameProfile;
import net.minecraft.class_1657;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({class_1657.class})
public interface PlayerAccessor {
   @Accessor("field_7507")
   @Mutable
   void setGameProfile(GameProfile var1);
}
