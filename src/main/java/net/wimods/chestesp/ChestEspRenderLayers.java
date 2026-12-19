/*
 * Copyright (c) 2023-2026 Wurst-Imperium and contributors.
 *
 * This source code is subject to the terms of the GNU General Public
 * License, version 3. If a copy of the GPL was not distributed with this
 * file, You can obtain one at: https://www.gnu.org/licenses/gpl-3.0.txt
 */
package net.wimods.chestesp;

import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;

public enum ChestEspRenderLayers
{
	;
	
	public static final RenderType LINES = RenderType.create("chestesp:lines",
		RenderSetup.nonOitBuilder(ChestEspPipelines.DEPTH_TEST_LINES)
			.setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
			.createRenderSetup());
	
	public static final RenderType ESP_LINES =
		RenderType.create("chestesp:esp_lines",
			RenderSetup.nonOitBuilder(ChestEspPipelines.ESP_LINES)
				.setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
				.createRenderSetup());
	
	public static final RenderType QUADS = RenderType.create("chestesp:quads",
		RenderSetup.nonOitBuilder(ChestEspPipelines.QUADS).sortOnUpload()
			.createRenderSetup());
	
	public static final RenderType ESP_QUADS =
		RenderType.create("chestesp:esp_quads",
			RenderSetup.nonOitBuilder(ChestEspPipelines.ESP_QUADS)
				.sortOnUpload().createRenderSetup());
	
	public static RenderType getQuads(boolean depthTest)
	{
		return depthTest ? QUADS : ESP_QUADS;
	}
	
	public static RenderType getLines(boolean depthTest)
	{
		return depthTest ? LINES : ESP_LINES;
	}
}
