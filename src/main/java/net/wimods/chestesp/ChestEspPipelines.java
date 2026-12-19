/*
 * Copyright (c) 2023-2026 Wurst-Imperium and contributors.
 *
 * This source code is subject to the terms of the GNU General Public
 * License, version 3. If a copy of the GPL was not distributed with this
 * file, You can obtain one at: https://www.gnu.org/licenses/gpl-3.0.txt
 */
package net.wimods.chestesp;

import java.util.Optional;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import com.mojang.blaze3d.pipeline.PipelineCache;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;

import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.resources.Identifier;

public enum ChestEspPipelines
{
	;
	
	private static final RenderPipeline.Snippet FOGLESS_LINES_SNIPPET =
		RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
			.withBindGroupLayout(BindGroupLayouts.PROJECTION)
			.withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
			.withVertexShader(Identifier.parse("chestesp:core/fogless_lines"))
			.withFragmentShader(Identifier.parse("chestesp:core/fogless_lines"))
			.withColorTargetState(
				new ColorTargetState(BlendFunction.TRANSLUCENT))
			.withCull(false)
			.withVertexBinding(0,
				DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH)
			.withPrimitiveTopology(PrimitiveTopology.LINES).buildSnippet();
	
	public static final RenderPipeline DEPTH_TEST_LINES = RenderPipeline
		.builder(FOGLESS_LINES_SNIPPET)
		.withLocation(Identifier.parse("chestesp:pipeline/depth_test_lines"))
		.withDepthStencilState(DepthStencilState.DEFAULT).build();
	
	public static final RenderPipeline ESP_LINES =
		RenderPipeline.builder(FOGLESS_LINES_SNIPPET)
			.withLocation(Identifier.parse("chestesp:pipeline/esp_lines"))
			.withDepthStencilState(Optional.empty()).build();
	
	private static final RenderPipeline.Snippet QUADS_SNIPPET = RenderPipeline
		.builder(RenderPipelines.GLOBALS_SNIPPET)
		.withBindGroupLayout(BindGroupLayouts.PROJECTION)
		.withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
		.withVertexShader(Identifier.parse("minecraft:core/position_color"))
		.withFragmentShader(Identifier.parse("minecraft:core/position_color"))
		.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
		.withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
		.withPrimitiveTopology(PrimitiveTopology.QUADS).buildSnippet();
	
	public static final RenderPipeline QUADS =
		RenderPipeline.builder(QUADS_SNIPPET)
			.withLocation(Identifier.parse("chestesp:pipeline/quads"))
			.withDepthStencilState(DepthStencilState.DEFAULT).withCull(true)
			.build();
	
	public static final RenderPipeline ESP_QUADS =
		RenderPipeline.builder(QUADS_SNIPPET)
			.withLocation(Identifier.parse("chestesp:pipeline/esp_quads"))
			.withDepthStencilState(Optional.empty()).withCull(true).build();
	
	public static Stream<PipelineCache.Key> pipelinesToPrecompile()
	{
		List<PipelineCache.Key> pipelines = new ArrayList<>();
		RenderPipelines.precompiledDynamic(pipelines, DEPTH_TEST_LINES,
			RenderPassLayouts.COLOR_DEPTH);
		RenderPipelines.precompiledDynamic(pipelines, ESP_LINES,
			RenderPassLayouts.COLOR_DEPTH);
		RenderPipelines.precompiledDynamic(pipelines, QUADS,
			RenderPassLayouts.COLOR_DEPTH);
		RenderPipelines.precompiledDynamic(pipelines, ESP_QUADS,
			RenderPassLayouts.COLOR_DEPTH);
		return pipelines.stream();
	}
}
