package com.peter.peterutils.dungeons.starmob;

import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

/** Blade's no-depth box pipelines, adapted for this Minecraft rendering API. */
public final class StarMobRenderTypes {
    private static final DepthStencilState NO_DEPTH = new DepthStencilState(CompareOp.ALWAYS_PASS, false);
    public static final RenderType OUTLINE = create("star_mob_outline", RenderPipelines.LINES_SNIPPET);
    public static final RenderType FILLED = create("star_mob_fill", RenderPipelines.DEBUG_FILLED_SNIPPET);

    private StarMobRenderTypes() { }

    private static RenderType create(String name, RenderPipeline.Snippet snippet) {
        var pipeline = RenderPipelines.register(RenderPipeline.builder(snippet)
            .withLocation(Identifier.fromNamespaceAndPath("peterutils", name))
            .withDepthStencilState(NO_DEPTH)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withCull(false)
            .build());
        return RenderType.create("peterutils_" + name, RenderSetup.builder(pipeline).createRenderSetup());
    }
}
