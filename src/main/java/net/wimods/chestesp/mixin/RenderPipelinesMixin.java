/*
 * Copyright (c) 2023-2026 Wurst-Imperium and contributors.
 *
 * This source code is subject to the terms of the GNU General Public
 * License, version 3. If a copy of the GPL was not distributed with this
 * file, You can obtain one at: https://www.gnu.org/licenses/gpl-3.0.txt
 */
package net.wimods.chestesp.mixin;

import java.util.stream.Stream;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mojang.blaze3d.pipeline.PipelineCache;

import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.wimods.chestesp.ChestEspPipelines;

@Mixin(RenderPipelines.class)
public abstract class RenderPipelinesMixin
{
	@Inject(method = "dynamicPipelinesToPrecompile",
		at = @At("RETURN"),
		cancellable = true)
	private static void addChestEspPipelines(
		CallbackInfoReturnable<Stream<PipelineCache.Key>> cir)
	{
		cir.setReturnValue(Stream.concat(cir.getReturnValue(),
			ChestEspPipelines.pipelinesToPrecompile()));
	}
}
