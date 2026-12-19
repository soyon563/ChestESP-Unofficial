/*
 * Copyright (c) 2023-2026 Wurst-Imperium and contributors.
 *
 * This source code is subject to the terms of the GNU General Public
 * License, version 3. If a copy of the GPL was not distributed with this
 * file, You can obtain one at: https://www.gnu.org/licenses/gpl-3.0.txt
 */
package net.wimods.chestesp.util;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

public enum RenderUtils
{
	;
	
	private static final Minecraft MC = Minecraft.getInstance();
	
	public static void getTracerOrigin(float partialTicks, float[] result)
	{
		float yaw = MC.player.getViewYRot(partialTicks);
		float pitch = MC.player.getViewXRot(partialTicks);
		float adjustedYaw = -Mth.wrapDegrees(yaw) * Mth.DEG_TO_RAD - Mth.PI;
		float cosYaw = Mth.cos(adjustedYaw);
		float sinYaw = Mth.sin(adjustedYaw);
		float adjustedPitch = -Mth.wrapDegrees(pitch) * Mth.DEG_TO_RAD;
		float nCosPitch = -Mth.cos(adjustedPitch);
		float sinPitch = Mth.sin(adjustedPitch);
		float scale =
			MC.options.getCameraType() == CameraType.THIRD_PERSON_FRONT ? -10
				: 10;
		
		result[0] = sinYaw * nCosPitch * scale;
		result[1] = sinPitch * scale;
		result[2] = cosYaw * nCosPitch * scale;
	}
	
	public static void drawLine(PoseStack matrices, VertexConsumer buffer,
		float x1, float y1, float z1, float x2, float y2, float z2, int color)
	{
		Pose entry = matrices.last();
		float dx = x2 - x1;
		float dy = y2 - y1;
		float dz = z2 - z1;
		float length = Mth.sqrt(dx * dx + dy * dy + dz * dz);
		if(length == 0)
			return;
		
		float normalX = dx / length;
		float normalY = dy / length;
		float normalZ = dz / length;
		buffer.addVertex(entry, x1, y1, z1).setColor(color)
			.setNormal(entry, normalX, normalY, normalZ).setLineWidth(2);
		
		// If the line goes through the screen, add another vertex there. This
		// works around a bug in Minecraft's line shader.
		float t = -(x1 * normalX + y1 * normalY + z1 * normalZ);
		if(t > 0 && t < length)
		{
			float closeX = normalX * t + x1;
			float closeY = normalY * t + y1;
			float closeZ = normalZ * t + z1;
			buffer.addVertex(entry, closeX, closeY, closeZ).setColor(color)
				.setNormal(entry, normalX, normalY, normalZ).setLineWidth(2);
			buffer.addVertex(entry, closeX, closeY, closeZ).setColor(color)
				.setNormal(entry, normalX, normalY, normalZ).setLineWidth(2);
		}
		
		buffer.addVertex(entry, x2, y2, z2).setColor(color)
			.setNormal(entry, normalX, normalY, normalZ).setLineWidth(2);
	}
	
	public static void drawSolidBox(PoseStack matrices, VertexConsumer buffer,
		AABB box, double offsetX, double offsetY, double offsetZ, int color)
	{
		PoseStack.Pose entry = matrices.last();
		float x1 = (float)(box.minX + offsetX);
		float y1 = (float)(box.minY + offsetY);
		float z1 = (float)(box.minZ + offsetZ);
		float x2 = (float)(box.maxX + offsetX);
		float y2 = (float)(box.maxY + offsetY);
		float z2 = (float)(box.maxZ + offsetZ);
		
		buffer.addVertex(entry, x1, y1, z1).setColor(color);
		buffer.addVertex(entry, x2, y1, z1).setColor(color);
		buffer.addVertex(entry, x2, y1, z2).setColor(color);
		buffer.addVertex(entry, x1, y1, z2).setColor(color);
		
		buffer.addVertex(entry, x1, y2, z1).setColor(color);
		buffer.addVertex(entry, x1, y2, z2).setColor(color);
		buffer.addVertex(entry, x2, y2, z2).setColor(color);
		buffer.addVertex(entry, x2, y2, z1).setColor(color);
		
		buffer.addVertex(entry, x1, y1, z1).setColor(color);
		buffer.addVertex(entry, x1, y2, z1).setColor(color);
		buffer.addVertex(entry, x2, y2, z1).setColor(color);
		buffer.addVertex(entry, x2, y1, z1).setColor(color);
		
		buffer.addVertex(entry, x2, y1, z1).setColor(color);
		buffer.addVertex(entry, x2, y2, z1).setColor(color);
		buffer.addVertex(entry, x2, y2, z2).setColor(color);
		buffer.addVertex(entry, x2, y1, z2).setColor(color);
		
		buffer.addVertex(entry, x1, y1, z2).setColor(color);
		buffer.addVertex(entry, x2, y1, z2).setColor(color);
		buffer.addVertex(entry, x2, y2, z2).setColor(color);
		buffer.addVertex(entry, x1, y2, z2).setColor(color);
		
		buffer.addVertex(entry, x1, y1, z1).setColor(color);
		buffer.addVertex(entry, x1, y1, z2).setColor(color);
		buffer.addVertex(entry, x1, y2, z2).setColor(color);
		buffer.addVertex(entry, x1, y2, z1).setColor(color);
	}
	
	public static void drawOutlinedBox(PoseStack matrices,
		VertexConsumer buffer, AABB box, double offsetX, double offsetY,
		double offsetZ, int color)
	{
		PoseStack.Pose entry = matrices.last();
		float x1 = (float)(box.minX + offsetX);
		float y1 = (float)(box.minY + offsetY);
		float z1 = (float)(box.minZ + offsetZ);
		float x2 = (float)(box.maxX + offsetX);
		float y2 = (float)(box.maxY + offsetY);
		float z2 = (float)(box.maxZ + offsetZ);
		
		// bottom lines
		buffer.addVertex(entry, x1, y1, z1).setColor(color)
			.setNormal(entry, 1, 0, 0).setLineWidth(2);
		buffer.addVertex(entry, x2, y1, z1).setColor(color)
			.setNormal(entry, 1, 0, 0).setLineWidth(2);
		buffer.addVertex(entry, x1, y1, z1).setColor(color)
			.setNormal(entry, 0, 0, 1).setLineWidth(2);
		buffer.addVertex(entry, x1, y1, z2).setColor(color)
			.setNormal(entry, 0, 0, 1).setLineWidth(2);
		buffer.addVertex(entry, x2, y1, z1).setColor(color)
			.setNormal(entry, 0, 0, 1).setLineWidth(2);
		buffer.addVertex(entry, x2, y1, z2).setColor(color)
			.setNormal(entry, 0, 0, 1).setLineWidth(2);
		buffer.addVertex(entry, x1, y1, z2).setColor(color)
			.setNormal(entry, 1, 0, 0).setLineWidth(2);
		buffer.addVertex(entry, x2, y1, z2).setColor(color)
			.setNormal(entry, 1, 0, 0).setLineWidth(2);
		
		// top lines
		buffer.addVertex(entry, x1, y2, z1).setColor(color)
			.setNormal(entry, 1, 0, 0).setLineWidth(2);
		buffer.addVertex(entry, x2, y2, z1).setColor(color)
			.setNormal(entry, 1, 0, 0).setLineWidth(2);
		buffer.addVertex(entry, x1, y2, z1).setColor(color)
			.setNormal(entry, 0, 0, 1).setLineWidth(2);
		buffer.addVertex(entry, x1, y2, z2).setColor(color)
			.setNormal(entry, 0, 0, 1).setLineWidth(2);
		buffer.addVertex(entry, x2, y2, z1).setColor(color)
			.setNormal(entry, 0, 0, 1).setLineWidth(2);
		buffer.addVertex(entry, x2, y2, z2).setColor(color)
			.setNormal(entry, 0, 0, 1).setLineWidth(2);
		buffer.addVertex(entry, x1, y2, z2).setColor(color)
			.setNormal(entry, 1, 0, 0).setLineWidth(2);
		buffer.addVertex(entry, x2, y2, z2).setColor(color)
			.setNormal(entry, 1, 0, 0).setLineWidth(2);
		
		// side lines
		buffer.addVertex(entry, x1, y1, z1).setColor(color)
			.setNormal(entry, 0, 1, 0).setLineWidth(2);
		buffer.addVertex(entry, x1, y2, z1).setColor(color)
			.setNormal(entry, 0, 1, 0).setLineWidth(2);
		buffer.addVertex(entry, x2, y1, z1).setColor(color)
			.setNormal(entry, 0, 1, 0).setLineWidth(2);
		buffer.addVertex(entry, x2, y2, z1).setColor(color)
			.setNormal(entry, 0, 1, 0).setLineWidth(2);
		buffer.addVertex(entry, x1, y1, z2).setColor(color)
			.setNormal(entry, 0, 1, 0).setLineWidth(2);
		buffer.addVertex(entry, x1, y2, z2).setColor(color)
			.setNormal(entry, 0, 1, 0).setLineWidth(2);
		buffer.addVertex(entry, x2, y1, z2).setColor(color)
			.setNormal(entry, 0, 1, 0).setLineWidth(2);
		buffer.addVertex(entry, x2, y2, z2).setColor(color)
			.setNormal(entry, 0, 1, 0).setLineWidth(2);
	}
}
