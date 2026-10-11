package dev.matswuuu.simulator.visual.beam;

import dev.matswuuu.simulator.visual.VisualObject;
import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.opengl.OpenGlHelper;
import dev.xdark.clientapi.render.BufferBuilder;
import dev.xdark.clientapi.render.DefaultVertexFormats;
import dev.xdark.clientapi.render.Tessellator;
import dev.xdark.clientapi.resource.ResourceLocation;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.math.V3;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.lwjgl.opengl.GL11;

import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

@Setter
@Getter
public class GuardianBeam extends AbstractElement<GuardianBeam> implements VisualObject {

    private ResourceLocation texture = ResourceLocation.of("textures/entity/guardian_beam.png");
    private V3 end = new V3();
    private UUID objectId;
    @Setter(AccessLevel.NONE)
    private TreeMap<Integer, Integer> colorOverrides = new TreeMap<>();
    private long createdAt;

    public GuardianBeam() {
        setOrigin(new V3(0.5, 0.5, 0.5));
        setFrustumCulling(false);
    }

    public void setStart(V3 start) {
        setPos(start);
    }

    public V3 getStart() {
        return getPos();
    }

    public void setColorOverrides(Map<Integer, Integer> overrides) {
        this.colorOverrides = new TreeMap<>(overrides);
    }

    private Color resolveColor() {
        if (colorOverrides.isEmpty()) {
            return getColor();
        }

        int elapsed = (int) (System.currentTimeMillis() - createdAt);
        Map.Entry<Integer, Integer> floor = colorOverrides.floorEntry(elapsed);
        if (floor == null) {
            Map.Entry<Integer, Integer> first = colorOverrides.firstEntry();
            float t = (float) elapsed / first.getKey();
            return getColor().lerpRGB(new Color(first.getValue()), Math.min(t, 1.0f));
        }

        Map.Entry<Integer, Integer> higher = colorOverrides.higherEntry(floor.getKey());
        if (higher == null) {
            return new Color(floor.getValue());
        }

        int interval = higher.getKey() - floor.getKey();
        float t = interval > 0 ? (float) (elapsed - floor.getKey()) / interval : 1.0f;
        return new Color(floor.getValue()).lerpRGB(new Color(higher.getValue()), t);
    }

    @Override
    public void render(double partialTicks, double mouseX, double mouseY) {
        Tessellator tessellator = Enginex.getTessellator();
        BufferBuilder buffer = tessellator.getBufferBuilder();

        GlStateManager.pushMatrix();

        // Save/prepare state
        GlStateManager.enableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();

        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(
                GL11.GL_SRC_ALPHA,
                GL11.GL_ONE,
                GL11.GL_ONE,
                GL11.GL_ZERO
        );

        // Important: do not let transparent beam break depth
        GlStateManager.depthMask(false);

        // Reset color
        GlStateManager.color(1F, 1F, 1F, 1F);

        Enginex.getClientApi().renderEngine().bindTexture(texture);

        GlStateManager.glTexParameteri(
                GL11.GL_TEXTURE_2D,
                GL11.GL_TEXTURE_WRAP_S,
                GL11.GL_REPEAT
        );
        GlStateManager.glTexParameteri(
                GL11.GL_TEXTURE_2D,
                GL11.GL_TEXTURE_WRAP_T,
                GL11.GL_REPEAT
        );

        OpenGlHelper.setLightmapTextureCoords(
                OpenGlHelper.lightmapTexUnit,
                240F,
                240F
        );


        float worldTime = (float)
                (Enginex.getWorld().getTotalTime() + partialTicks);

        float texOffset = worldTime * 0.5F % 1.0F;

        V3 beam = getEnd().subtract(getStart());
        double length = beam.getLength();
        beam = beam.normalize();

        double angle = Math.toDegrees(Math.acos(-beam.getY()));

        double axisX = beam.getZ();
        double axisZ = beam.getX();

        if (Math.abs(beam.getX()) < 1e-6 &&
                Math.abs(beam.getZ()) < 1e-6) {
            axisX = 1;
            axisZ = 0;
        }


        GlStateManager.scale(16, 16, 16);

        GlStateManager.rotate(
                (float) angle,
                (float) axisX,
                0F,
                (float) axisZ
        );


        double rot = worldTime * -0.075D;

        double x0 = Math.cos(rot + Math.PI) * 0.2D;
        double z0 = Math.sin(rot + Math.PI) * 0.2D;

        double x1 = Math.cos(rot) * 0.2D;
        double z1 = Math.sin(rot) * 0.2D;

        double x2 = Math.cos(rot + Math.PI / 2D) * 0.2D;
        double z2 = Math.sin(rot + Math.PI / 2D) * 0.2D;

        double x3 = Math.cos(rot + Math.PI * 1.5D) * 0.2D;
        double z3 = Math.sin(rot + Math.PI * 1.5D) * 0.2D;


        double ox0 = Math.cos(rot + 2.35619D) * 0.282D;
        double oz0 = Math.sin(rot + 2.35619D) * 0.282D;

        double ox1 = Math.cos(rot + Math.PI / 4D) * 0.282D;
        double oz1 = Math.sin(rot + Math.PI / 4D) * 0.282D;

        double ox2 = Math.cos(rot + 3.92699D) * 0.282D;
        double oz2 = Math.sin(rot + 3.92699D) * 0.282D;

        double ox3 = Math.cos(rot + 5.49778D) * 0.282D;
        double oz3 = Math.sin(rot + 5.49778D) * 0.282D;


        double v0 = -1 + texOffset;
        double v1 = length * 2.5 + v0;


        // apply color
        resolveColor().apply(1.0);


        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);


        buffer.pos(x0, length, z0).tex(.4999, v1).endVertex();
        buffer.pos(x0, 0, z0).tex(.4999, v0).endVertex();
        buffer.pos(x1, 0, z1).tex(0, v0).endVertex();
        buffer.pos(x1, length, z1).tex(0, v1).endVertex();


        buffer.pos(x2, length, z2).tex(.4999, v1).endVertex();
        buffer.pos(x2, 0, z2).tex(.4999, v0).endVertex();
        buffer.pos(x3, 0, z3).tex(0, v0).endVertex();
        buffer.pos(x3, length, z3).tex(0, v1).endVertex();


        buffer.pos(ox0, length, oz0).tex(.5,.5).endVertex();
        buffer.pos(ox1, length, oz1).tex(1,.5).endVertex();
        buffer.pos(ox3, length, oz3).tex(1,0).endVertex();
        buffer.pos(ox2, length, oz2).tex(.5,0).endVertex();


        tessellator.draw();

        GlStateManager.color(1F, 1F, 1F, 1F);

        GlStateManager.enableLighting();
        GlStateManager.enableCull();

        GlStateManager.disableBlend();

        GlStateManager.depthMask(true);

        OpenGlHelper.setLightmapTextureCoords(
                OpenGlHelper.lightmapTexUnit,
                0F,
                0F
        );

        GlStateManager.popMatrix();
    }

}
