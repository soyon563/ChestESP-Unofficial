/*
 * Copyright (c) 2023-2026 Wurst-Imperium and contributors.
 *
 * This source code is subject to the terms of the GNU General Public
 * License, version 3. If a copy of the GPL was not distributed with this
 * file, You can obtain one at: https://www.gnu.org/licenses/gpl-3.0.txt
 */
package net.wimods.chestesp;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.autoconfig.ConfigHolder;
import me.shedaniel.autoconfig.serializer.GsonConfigSerializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import com.mojang.renderpearl.api.commands.RenderPass;
import net.minecraft.client.Camera;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.wimods.chestesp.util.ChunkUtils;
import net.wimods.chestesp.util.PlausibleAnalytics;
import net.wimods.chestesp.util.RenderUtils;
import net.wimods.chestesp.util.WiModsBufferSource;

public final class ChestEspMod
{
	private static final Minecraft MC = Minecraft.getInstance();
	private static final PoseStack RENDER_POSE_STACK = new PoseStack();
	public static final Logger LOGGER = LoggerFactory.getLogger("ChestESP");
	
	private final ConfigHolder<ChestEspConfig> configHolder;
	private final PlausibleAnalytics plausible;
	private final ChestEspGroupManager groups;
	private final KeyMapping toggleKey;
	private final ArrayList<RenderEntry> renderEntries = new ArrayList<>();
	private final float[] tracerStart = new float[3];
	
	private boolean enabled;
	private int renderEntryCount;
	private WiModsBufferSource quadsSource;
	private WiModsBufferSource linesSource;
	private boolean preparedQuads;
	private boolean preparedLines;
	
	private static final class RenderEntry
	{
		private AABB box;
		private Entity entity;
		private int fillColor;
		private int lineColor;
		
		private void set(AABB box, Entity entity, int fillColor, int lineColor)
		{
			this.box = box;
			this.entity = entity;
			this.fillColor = fillColor;
			this.lineColor = lineColor;
		}
		
		private void clear()
		{
			box = null;
			entity = null;
		}
	}
	
	public ChestEspMod()
	{
		LOGGER.info("Starting ChestESP...");
		
		configHolder = AutoConfig.register(ChestEspConfig.class,
			GsonConfigSerializer::new);
		
		groups = new ChestEspGroupManager(configHolder);
		
		KeyMapping.Category kbCategory = KeyMapping.Category
			.register(Identifier.fromNamespaceAndPath("chestesp", "chestesp"));
		toggleKey = KeyMappingHelper
			.registerKeyMapping(new KeyMapping("key.chestesp.toggle",
				InputConstants.UNKNOWN.getValue(), kbCategory));
		
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			setEnabled(configHolder.get().enable);
			while(toggleKey.consumeClick())
				setEnabled(!enabled);
			
			if(enabled)
				updateCache(client);
		});
		ClientLifecycleEvents.CLIENT_STOPPING
			.register(client -> closeRenderBuffers());
		
		plausible = new PlausibleAnalytics(configHolder, groups, toggleKey);
		plausible.pageview("/");
	}
	
	public void setEnabled(boolean enabled)
	{
		if(this.enabled == enabled)
			return;
		
		LOGGER.info("{} ChestESP.", enabled ? "Enabling" : "Disabling");
		
		this.enabled = enabled;
		
		if(!enabled)
		{
			discardPreparedRender();
			groups.allGroups.forEach(ChestEspGroup::clear);
			clearRenderEntries();
		}
		
		if(configHolder.get().enable != enabled)
		{
			configHolder.get().enable = enabled;
			configHolder.save();
		}
	}
	
	private void updateCache(Minecraft client)
	{
		int previousEntryCount = renderEntryCount;
		renderEntryCount = 0;
		
		if(client.level == null || client.player == null)
		{
			groups.allGroups.forEach(ChestEspGroup::clear);
			clearUnusedRenderEntries(0, previousEntryCount);
			return;
		}
		
		groups.allGroups.forEach(ChestEspGroup::clear);
		
		ChestEspConfig config = configHolder.get();
		int renderDistance = Math.max(8, Math.min(256, config.render_distance));
		double maxDistanceSquared = (double)renderDistance * renderDistance;
		double playerX = client.player.getX();
		double playerY = client.player.getY();
		double playerZ = client.player.getZ();
		
		var blockEntities =
			ChunkUtils.getLoadedBlockEntities(renderDistance).iterator();
		while(blockEntities.hasNext())
		{
			BlockEntity be = blockEntities.next();
			var pos = be.getBlockPos();
			double dx = pos.getX() + 0.5 - playerX;
			double dy = pos.getY() + 0.5 - playerY;
			double dz = pos.getZ() + 0.5 - playerZ;
			if(dx * dx + dy * dy + dz * dz > maxDistanceSquared)
				continue;
			
			for(ChestEspBlockGroup group : groups.blockGroups)
				if(group.isEnabled())
					group.addIfMatches(be);
		}
		
		for(Entity entity : client.level.entitiesForRendering())
		{
			double dx = entity.getX() - playerX;
			double dy = entity.getY() - playerY;
			double dz = entity.getZ() - playerZ;
			if(dx * dx + dy * dy + dz * dz > maxDistanceSquared)
				continue;
			
			for(ChestEspEntityGroup group : groups.entityGroups)
				if(group.isEnabled())
					group.addIfMatches(entity);
		}
		
		for(ChestEspEntityGroup group : groups.entityGroups)
			group.updateBoxes();
		
		for(ChestEspGroup group : groups.allGroups)
		{
			if(!group.isEnabled())
				continue;
			
			int fillColor = group.getColorI(0x40);
			int lineColor = group.getColorI(0x80);
			for(int i = 0; i < group.getBoxCount(); i++)
			{
				Entity entity = group instanceof ChestEspEntityGroup entityGroup
					? entityGroup.getEntity(i) : null;
				addRenderEntry(group.getBox(i), entity, fillColor, lineColor);
			}
		}
		
		clearUnusedRenderEntries(renderEntryCount, previousEntryCount);
	}
	
	private void addRenderEntry(AABB box, Entity entity, int fillColor,
		int lineColor)
	{
		if(renderEntryCount == renderEntries.size())
			renderEntries.add(new RenderEntry());
		
		renderEntries.get(renderEntryCount++).set(box, entity, fillColor,
			lineColor);
	}
	
	private void clearRenderEntries()
	{
		clearUnusedRenderEntries(0, renderEntryCount);
		renderEntryCount = 0;
	}
	
	private void clearUnusedRenderEntries(int start, int end)
	{
		for(int i = start; i < end; i++)
			renderEntries.get(i).clear();
	}
	
	public boolean shouldCancelViewBobbing()
	{
		return enabled && configHolder.get().style.hasLines();
	}
	
	public void prepareRender(float partialTicks)
	{
		discardPreparedRender();
		
		if(!enabled || renderEntryCount == 0)
			return;
		
		ChestEspStyle style = configHolder.get().style;
		boolean hasBoxes = style.hasBoxes();
		boolean hasLines = style.hasLines();
		Camera camera = MC.gameRenderer.mainCamera();
		if(camera == null || MC.player == null)
			return;
		
		double cameraX = camera.position().x;
		double cameraY = camera.position().y;
		double cameraZ = camera.position().z;
		double cameraOffsetX = -cameraX;
		double cameraOffsetY = -cameraY;
		double cameraOffsetZ = -cameraZ;
		Frustum frustum = hasLines ? null : camera.getCullFrustum();
		
		if(hasBoxes && quadsSource == null)
			quadsSource = new WiModsBufferSource();
		if((hasBoxes || hasLines) && linesSource == null)
			linesSource = new WiModsBufferSource();
		
		VertexConsumer quads = hasBoxes
			? quadsSource.getBuffer(ChestEspRenderLayers.getQuads(false))
			: null;
		VertexConsumer lines = linesSource == null ? null
			: linesSource.getBuffer(ChestEspRenderLayers.getLines(false));
		if(hasLines)
			RenderUtils.getTracerOrigin(partialTicks, tracerStart);
		
		for(int i = 0; i < renderEntryCount; i++)
		{
			RenderEntry entry = renderEntries.get(i);
			AABB box = entry.box;
			if(frustum != null && !frustum.isVisible(box))
				continue;
			
			double entityOffsetX = 0;
			double entityOffsetY = 0;
			double entityOffsetZ = 0;
			Entity entity = entry.entity;
			if(entity != null && !entity.isRemoved())
			{
				entityOffsetX =
					Mth.lerp(partialTicks, entity.xOld, entity.getX())
						- entity.getX();
				entityOffsetY =
					Mth.lerp(partialTicks, entity.yOld, entity.getY())
						- entity.getY();
				entityOffsetZ =
					Mth.lerp(partialTicks, entity.zOld, entity.getZ())
						- entity.getZ();
			}
			
			double offsetX = cameraOffsetX + entityOffsetX;
			double offsetY = cameraOffsetY + entityOffsetY;
			double offsetZ = cameraOffsetZ + entityOffsetZ;
			if(hasBoxes)
			{
				RenderUtils.drawSolidBox(RENDER_POSE_STACK, quads, box, offsetX,
					offsetY, offsetZ, entry.fillColor);
				RenderUtils.drawOutlinedBox(RENDER_POSE_STACK, lines, box,
					offsetX, offsetY, offsetZ, entry.lineColor);
			}
			if(hasLines)
			{
				RenderUtils.drawLine(RENDER_POSE_STACK, lines, tracerStart[0],
					tracerStart[1], tracerStart[2],
					(float)((box.minX + box.maxX) * 0.5 + offsetX),
					(float)((box.minY + box.maxY) * 0.5 + offsetY),
					(float)((box.minZ + box.maxZ) * 0.5 + offsetZ),
					entry.lineColor);
			}
		}
		
		if(quadsSource != null)
			quadsSource.upload();
		if(linesSource != null)
			linesSource.upload();
		
		preparedQuads = hasBoxes;
		preparedLines = hasBoxes || hasLines;
	}
	
	public void onRender(RenderPass renderPass)
	{
		if(preparedQuads)
			quadsSource.draw(renderPass);
		if(preparedLines)
			linesSource.draw(renderPass);
		
		preparedQuads = false;
		preparedLines = false;
	}
	
	private void discardPreparedRender()
	{
		preparedQuads = false;
		preparedLines = false;
	}
	
	public void endRenderFrame()
	{
		preparedQuads = false;
		preparedLines = false;
		if(quadsSource != null)
			quadsSource.endFrame();
		if(linesSource != null)
			linesSource.endFrame();
	}
	
	private void closeRenderBuffers()
	{
		if(quadsSource != null)
		{
			quadsSource.close();
			quadsSource = null;
		}
		if(linesSource != null)
		{
			linesSource.close();
			linesSource = null;
		}
		preparedQuads = false;
		preparedLines = false;
	}
	
	public static ChestEspMod getInstance()
	{
		return ChestEspModInitializer.getInstance();
	}
	
	public boolean isEnabled()
	{
		return enabled;
	}
	
	public ConfigHolder<ChestEspConfig> getConfigHolder()
	{
		return configHolder;
	}
	
	public PlausibleAnalytics getPlausible()
	{
		return plausible;
	}
}
