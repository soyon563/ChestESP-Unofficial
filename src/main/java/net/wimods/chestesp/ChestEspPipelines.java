/*
 * Copyright (c) 2023-2026 Wurst-Imperium and contributors.
 *
 * This source code is subject to the terms of the GNU General Public
 * License, version 3. If a copy of the GPL was not distributed with this
 * file, You can obtain one at: https://www.gnu.org/licenses/gpl-3.0.txt
 */
package net.wimods.chestesp;

import java.util.Optional;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;

import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.resources.Identifier;

public enum ChestEspPipelines
{
	;
	
	/**
	 * Based on the vanilla line pipeline, with depth testing enabled.
	 */
	public static final RenderPipeline DEPTH_TEST_LINES = createLinePipeline(
		"depth_test_lines", Optional.of(DepthStencilState.DEFAULT));
	
	/**
	 * Based on the vanilla line pipeline, with depth testing disabled.
	 */
	public static final RenderPipeline ESP_LINES =
		createLinePipeline("esp_lines", Optional.empty());
	
	/**
	 * Similar to the DEBUG_QUADS ShaderPipeline, but with culling enabled.
	 */
	public static final RenderPipeline QUADS =
		createQuadPipeline("quads", Optional.of(DepthStencilState.DEFAULT));
	
	/**
	 * Similar to the DEBUG_QUADS ShaderPipeline, but with culling enabled
	 * and no depth test.
	 */
	public static final RenderPipeline ESP_QUADS =
		createQuadPipeline("esp_quads", Optional.empty());
	
	private static RenderPipeline createLinePipeline(String name,
		Optional<DepthStencilState> depthStencilState)
	{
		return RenderPipelines.dynamicPipeline(name, "chestesp", key -> {
			return RenderPipeline.builder()
				.withBindGroupLayout(BindGroupLayouts.GLOBALS)
				.withBindGroupLayout(BindGroupLayouts.PROJECTION)
				.withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
				.withBindGroupLayout(BindGroupLayouts.FOG)
				.withLocation(Identifier.parse("chestesp:pipeline/" + key))
				.withVertexShader("core/rendertype_lines")
				.withFragmentShader("core/rendertype_lines")
				.withColorTargetState(
					new ColorTargetState(BlendFunction.TRANSLUCENT))
				.withDepthStencilState(depthStencilState).withCull(false)
				.withVertexBinding(0,
					DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH)
				.withPrimitiveTopology(PrimitiveTopology.LINES).build();
		});
	}
	
	private static RenderPipeline createQuadPipeline(String name,
		Optional<DepthStencilState> depthStencilState)
	{
		return RenderPipelines.dynamicPipeline(name, "chestesp", key -> {
			return RenderPipeline.builder()
				.withBindGroupLayout(BindGroupLayouts.GLOBALS)
				.withBindGroupLayout(BindGroupLayouts.PROJECTION)
				.withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
				.withLocation(Identifier.parse("chestesp:pipeline/" + key))
				.withVertexShader("core/position_color")
				.withFragmentShader("core/position_color")
				.withColorTargetState(
					new ColorTargetState(BlendFunction.TRANSLUCENT))
				.withDepthStencilState(depthStencilState).withCull(true)
				.withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
				.withPrimitiveTopology(PrimitiveTopology.QUADS).build();
		});
	}
}
