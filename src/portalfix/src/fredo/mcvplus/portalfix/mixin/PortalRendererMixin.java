package fredo.mcvplus.portalfix.mixin;

import java.util.ArrayList;
import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import qouteall.imm_ptl.core.render.context_management.RenderStates;

/**
 * Fixes a first-frame crash in Immersive Portals Reborn 7.0.18 with Iris
 * shaders: "IllegalStateException: Basic projection matrix is not available".
 *
 * When the shader-compatible portal renderer starts (joining the server, or
 * the shader pipeline being rebuilt) while a portal is already in view,
 * PortalRenderer.getPortalsToRender() asks for the camera's projection matrix
 * to cull portals before RenderStates.basicProjectionMatrix has been set for
 * that frame, and RenderStates.getBasicProjectionMatrix() throws.
 *
 * The fix: if the matrix isn't there yet, render no portals for that one
 * frame. From the next frame on the matrix exists and portals draw normally.
 */
@Pseudo
@Mixin(targets = "qouteall.imm_ptl.core.render.renderer.PortalRenderer", remap = false)
public abstract class PortalRendererMixin {

    @Unique
    private static boolean mcvplus$logged = false;

    @Inject(method = "getPortalsToRender", at = @At("HEAD"), cancellable = true, remap = false)
    private void mcvplus$skipUntilProjectionReady(CallbackInfoReturnable<List<?>> cir) {
        if (RenderStates.basicProjectionMatrix == null) {
            if (!mcvplus$logged) {
                mcvplus$logged = true;
                System.out.println("[mc-vplus portal fix] Skipped portal rendering for a frame"
                        + " with no projection matrix yet (crash avoided).");
            }
            cir.setReturnValue(new ArrayList<>());
        }
    }
}
