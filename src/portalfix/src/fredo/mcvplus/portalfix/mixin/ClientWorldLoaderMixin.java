package fredo.mcvplus.portalfix.mixin;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Breaks an infinite loop between Immersive Portals Reborn (7.0.18) and
 * TCDCommons (5.9.1) on the client.
 *
 * The loop: Immersive Portals creates a "secondary" client world for the far
 * side of a portal -> ClientLevel's constructor runs TCDCommons' hook, which
 * calls Minecraft.execute(task) -> Immersive Portals wraps that task in
 * withSwitchedWorldFailSoft(dimension, task) -> that asks for the dimension's
 * world, which is not registered yet because it is still being built ->
 * createSecondaryClientWorld again -> ... -> StackOverflowError.
 *
 * The fix: remember which dimensions are being created right now. If a task
 * asks to switch into one of them, run the task directly instead (what
 * vanilla Minecraft does for execute() on the main thread).
 *
 * Only Immersive Portals' classes are touched. @Pseudo + "required": false
 * mean that if Immersive Portals is missing or changes these methods, the
 * patch simply does not apply instead of crashing the game.
 */
@Pseudo
@Mixin(targets = "qouteall.imm_ptl.core.ClientWorldLoader", remap = false)
public abstract class ClientWorldLoaderMixin {

    @Unique
    private static final Set<ResourceKey<Level>> mcvplus$creating = new HashSet<>();

    @Unique
    private static boolean mcvplus$logged = false;

    @Inject(method = "createSecondaryClientWorld", at = @At("HEAD"), remap = false)
    private static void mcvplus$beginCreate(ResourceKey<Level> dimension,
                                            CallbackInfoReturnable<ClientLevel> cir) {
        mcvplus$creating.add(dimension);
    }

    @Inject(method = "createSecondaryClientWorld", at = @At("RETURN"), remap = false)
    private static void mcvplus$endCreate(ResourceKey<Level> dimension,
                                          CallbackInfoReturnable<ClientLevel> cir) {
        mcvplus$creating.remove(dimension);
    }

    @Inject(method = "withSwitchedWorldFailSoft", at = @At("HEAD"), cancellable = true, remap = false)
    private static void mcvplus$runDirectWhileCreating(ResourceKey<Level> dimension, Runnable task,
                                                       CallbackInfo ci) {
        if (mcvplus$creating.contains(dimension)) {
            if (!mcvplus$logged) {
                mcvplus$logged = true;
                System.out.println("[mc-vplus portal fix] Ran a task for " + dimension
                        + " directly while its world was being created (loop avoided).");
            }
            task.run();
            ci.cancel();
        }
    }
}
