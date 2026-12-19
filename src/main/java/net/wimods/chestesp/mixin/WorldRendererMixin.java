/*
 * Copyright (c) 2023-2026 Wurst-Imperium and contributors.
 *
 * This source code is subject to the terms of the GNU General Public
 * License, version 3. If a copy of the GPL was not distributed with this
 * file, You can obtain one at: https://www.gnu.org/licenses/gpl-3.0.txt
 */
package net.wimods.chestesp.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.renderpearl.api.commands.RenderPass;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.wimods.chestesp.ChestEspMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class WorldRendererMixin
{
	@Inject(method = "render", at = @At("HEAD"))
	private void prepareRender(CallbackInfo ci)
	{
		ChestEspMod chestEsp = ChestEspMod.getInstance();
		if(chestEsp == null || !chestEsp.isEnabled())
			return;
		
		float partialTicks = Minecraft.getInstance().getDeltaTracker()
			.getGameTimeDeltaPartialTick(false);
		chestEsp.prepareRender(partialTicks);
	}
	
	@Inject(method = "render", at = @At("TAIL"))
	private void endRenderFrame(CallbackInfo ci)
	{
		ChestEspMod chestEsp = ChestEspMod.getInstance();
		if(chestEsp != null)
			chestEsp.endRenderFrame();
	}
	
	@Inject(method = "executeSolid", at = @At("TAIL"))
	private void onRender(CallbackInfo ci,
		@Local(argsOnly = true) RenderPass renderPass)
	{
		ChestEspMod chestEsp = ChestEspMod.getInstance();
		if(chestEsp == null || !chestEsp.isEnabled())
			return;
		
		chestEsp.onRender(renderPass);
	}
}
