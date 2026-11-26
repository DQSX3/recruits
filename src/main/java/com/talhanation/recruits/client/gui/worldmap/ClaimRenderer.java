package com.talhanation.recruits.client.gui.worldmap;

import com.talhanation.recruits.client.gui.worldmap.ChunkTileManager;
import com.mojang.blaze3d.vertex.PoseStack;
import com.talhanation.recruits.client.ClientManager;
import com.talhanation.recruits.client.gui.faction.FactionEditScreen;
import com.talhanation.recruits.world.RecruitsClaim;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.level.ChunkPos;

import net.minecraft.resources.ResourceLocation;

import java.util.*;

public class ClaimRenderer {

    private static final ResourceLocation NODE_ICON_FOOD =
            new ResourceLocation("recruits", "textures/gui/worldmap/nodes/carrot.png");

    private static final ResourceLocation NODE_ICON_STONE =
            new ResourceLocation("recruits", "textures/gui/worldmap/nodes/cobblestone.png");

    private static final ResourceLocation NODE_ICON_GOLD =
            new ResourceLocation("recruits", "textures/gui/worldmap/nodes/gold_nugget.png");

    private static final ResourceLocation NODE_ICON_IRON =
            new ResourceLocation("recruits", "textures/gui/worldmap/nodes/iron_pickaxe.png");

    private static final ResourceLocation NODE_ICON_WOOD =
            new ResourceLocation("recruits", "textures/gui/worldmap/nodes/wooden_axe.png");

    /*
     * Tus iconos son imágenes grandes tipo 1024x1024.
     * Los dibujamos reducidos a tamaño de icono en el mapa.
     */
    private static final int NODE_ICON_TEXTURE_SIZE = 1024;
    private static final int NODE_ICON_DRAW_SIZE = 16;

    public static void renderClaimsOverlay(GuiGraphics guiGraphics, RecruitsClaim selectedClaim, double offsetX, double offsetZ, double scale) {
        if (ClientManager.recruitsClaims.isEmpty()) return;

        for (RecruitsClaim claim : ClientManager.recruitsClaims) {
            renderClaimFill(guiGraphics, claim, offsetX, offsetZ, scale);
        }

        for (RecruitsClaim claim : ClientManager.recruitsClaims) {
            renderClaimPassiveOutline(guiGraphics, claim, offsetX, offsetZ, scale);
        }

        for (RecruitsClaim claim : ClientManager.recruitsClaims) {
            renderCoreChunk(guiGraphics, claim, offsetX, offsetZ, scale);
        }

        for (RecruitsClaim claim : ClientManager.recruitsClaims) {
            renderClaimName(guiGraphics, claim, offsetX, offsetZ, scale);
        }

        for (RecruitsClaim claim : ClientManager.recruitsClaims) {
            renderNodeType(guiGraphics, claim, offsetX, offsetZ, scale);
        }

        if (selectedClaim != null) {
            renderClaimSelectedOutline(guiGraphics, selectedClaim, offsetX, offsetZ, scale);
        }
    }

    /**
     * Renders claims with transparent fill so route waypoints underneath are visible.
     * Outlines and selected outline are kept intact; only the fill becomes invisible.
     */
    public static void renderClaimsOverlayTransparent(GuiGraphics guiGraphics, RecruitsClaim selectedClaim, double offsetX, double offsetZ, double scale) {
        if (ClientManager.recruitsClaims.isEmpty()) return;

        // Skip fill — only draw outlines and selection so the claim boundaries stay visible
        for (RecruitsClaim claim : ClientManager.recruitsClaims) {
            renderClaimPassiveOutline(guiGraphics, claim, offsetX, offsetZ, scale);
        }

        for (RecruitsClaim claim : ClientManager.recruitsClaims) {
            renderCoreChunk(guiGraphics, claim, offsetX, offsetZ, scale);
        }

        for (RecruitsClaim claim : ClientManager.recruitsClaims) {
            renderNodeType(guiGraphics, claim, offsetX, offsetZ, scale);
        }


        if (selectedClaim != null) {
            renderClaimSelectedOutline(guiGraphics, selectedClaim, offsetX, offsetZ, scale);
        }
    }

    private static final int FOG_FILL_COLOR    = 0x30303030;
    private static final int FOG_OUTLINE_COLOR  = 0x80555555;

    private static boolean isAdminCreative() {
        net.minecraft.client.player.LocalPlayer player = Minecraft.getInstance().player;
        return player != null && player.hasPermissions(2) && player.isCreative();
    }

    public static boolean isClaimExplored(RecruitsClaim claim) {
        ChunkTileManager tileManager = ChunkTileManager.getInstance();
        for (ChunkPos chunk : claim.getClaimedChunks()) {
            if (tileManager.isChunkExplored(chunk)) return true;
        }
        return false;
    }

    private static void renderClaimFill(GuiGraphics guiGraphics, RecruitsClaim claim, double offsetX, double offsetZ, double scale) {
        if (claim.getClaimedChunks().isEmpty()) return;

        int factionFillColor = (190 << 24) | (getClaimColor(claim) & 0x00FFFFFF);
        boolean adminCreative = isAdminCreative();
        ChunkTileManager tileManager = ChunkTileManager.getInstance();

        for (ChunkPos chunk : claim.getClaimedChunks()) {
            boolean explored = adminCreative || tileManager.isChunkExplored(chunk);
            renderChunk(guiGraphics, chunk, explored ? factionFillColor : FOG_FILL_COLOR, offsetX, offsetZ, scale);
        }
    }

    private static void renderCoreChunk(GuiGraphics guiGraphics, RecruitsClaim claim, double offsetX, double offsetZ, double scale) {
        if (claim == null || claim.getCenter() == null) return;
        if (!claim.containsChunk(claim.getCenter())) return;

        boolean explored = !ClientManager.configFogOfWarEnabled || isAdminCreative() || ChunkTileManager.getInstance().isChunkExplored(claim.getCenter());
        if (!explored) return;

        ChunkPos core = claim.getCenter();
        double worldX = core.x * 16.0;
        double worldZ = core.z * 16.0;

        int x1 = (int) Math.floor(offsetX + worldX * scale);
        int z1 = (int) Math.floor(offsetZ + worldZ * scale);
        int x2 = (int) Math.floor(offsetX + (worldX + 16.0) * scale);
        int z2 = (int) Math.floor(offsetZ + (worldZ + 16.0) * scale);

        if (x2 <= x1) x2 = x1 + 1;
        if (z2 <= z1) z2 = z1 + 1;

        int width = x2 - x1;
        int height = z2 - z1;
        int size = Math.max(5, Math.min(width, height) / 2);
        int thickness = Math.max(1, size / 5);

        int centerX = x1 + width / 2;
        int centerZ = z1 + height / 2;

        int outerColor = 0xFFFFD700;
        int innerColor = 0xFF000000;

        // Cruz dorada con borde negro para que se vea sobre cualquier color de facción.
        guiGraphics.fill(centerX - size / 2, centerZ - thickness - 1, centerX + size / 2, centerZ + thickness + 1, innerColor);
        guiGraphics.fill(centerX - thickness - 1, centerZ - size / 2, centerX + thickness + 1, centerZ + size / 2, innerColor);
        guiGraphics.fill(centerX - size / 2, centerZ - thickness, centerX + size / 2, centerZ + thickness, outerColor);
        guiGraphics.fill(centerX - thickness, centerZ - size / 2, centerX + thickness, centerZ + size / 2, outerColor);
    }

    private static void renderChunk(GuiGraphics guiGraphics, ChunkPos chunk, int color, double offsetX, double offsetZ, double scale) {
        double worldX = chunk.x * 16.0;
        double worldZ = chunk.z * 16.0;

        int x1 = (int) Math.floor(offsetX + worldX * scale);
        int z1 = (int) Math.floor(offsetZ + worldZ * scale);

        int x2 = (int) Math.floor(offsetX + (worldX + 16.0) * scale);
        int z2 = (int) Math.floor(offsetZ + (worldZ + 16.0) * scale);

        if (x2 <= x1) x2 = x1 + 1;
        if (z2 <= z1) z2 = z1 + 1;

        guiGraphics.fill(x1, z1, x2, z2, color);
    }

    private static void renderClaimPassiveOutline(GuiGraphics guiGraphics, RecruitsClaim claim, double offsetX, double offsetZ, double scale) {
        if (claim.getClaimedChunks().isEmpty()) return;

        Set<ChunkPos> chunkSet = new HashSet<>(claim.getClaimedChunks());

        int factionOutlineColor = (200 << 24) | (getClaimColor(claim) & 0x00FFFFFF);
        int thickness = Math.max(1, (int)Math.round(scale * 0.5));
        boolean adminCreative = isAdminCreative();
        ChunkTileManager tileManager = ChunkTileManager.getInstance();

        for (ChunkPos chunk : claim.getClaimedChunks()) {
            boolean explored = adminCreative || !ClientManager.configFogOfWarEnabled || tileManager.isChunkExplored(chunk);
            int outlineColor = explored ? factionOutlineColor : FOG_OUTLINE_COLOR;

            boolean hasTop    = chunkSet.contains(new ChunkPos(chunk.x, chunk.z - 1));
            boolean hasBottom = chunkSet.contains(new ChunkPos(chunk.x, chunk.z + 1));
            boolean hasLeft   = chunkSet.contains(new ChunkPos(chunk.x - 1, chunk.z));
            boolean hasRight  = chunkSet.contains(new ChunkPos(chunk.x + 1, chunk.z));

            double worldX1 = chunk.x * 16.0;
            double worldZ1 = chunk.z * 16.0;

            int x1 = (int)Math.floor(offsetX + worldX1 * scale);
            int z1 = (int)Math.floor(offsetZ + worldZ1 * scale);
            int x2 = (int)Math.floor(offsetX + (worldX1 + 16.0) * scale);
            int z2 = (int)Math.floor(offsetZ + (worldZ1 + 16.0) * scale);

            if (x2 <= x1) x2 = x1 + 1;
            if (z2 <= z1) z2 = z1 + 1;

            if (!hasTop) {
                guiGraphics.fill(x1, z1, x2, z1 + thickness, outlineColor);
            }
            if (!hasBottom) {
                guiGraphics.fill(x1, z2 - thickness, x2, z2, outlineColor);
            }
            if (!hasLeft) {
                guiGraphics.fill(x1, z1, x1 + thickness, z2, outlineColor);
            }
            if (!hasRight) {
                guiGraphics.fill(x2 - thickness, z1, x2, z2, outlineColor);
            }
        }
    }

    private static void renderClaimSelectedOutline(GuiGraphics guiGraphics, RecruitsClaim claim, double offsetX, double offsetZ, double scale) {
        if (claim.getClaimedChunks().isEmpty()) return;

        Set<String> chunkSet = new HashSet<>();
        for (ChunkPos chunk : claim.getClaimedChunks()) {
            chunkSet.add(chunk.x + "," + chunk.z);
        }

        int borderColor = 0xFFFFFFFF;
        int borderThickness = Math.max(1, (int)(2 * scale / 2.0));

        for (ChunkPos chunk : claim.getClaimedChunks()) {
            boolean hasTop = chunkSet.contains(chunk.x + "," + (chunk.z - 1));
            boolean hasBottom = chunkSet.contains(chunk.x + "," + (chunk.z + 1));
            boolean hasLeft = chunkSet.contains((chunk.x - 1) + "," + chunk.z);
            boolean hasRight = chunkSet.contains((chunk.x + 1) + "," + chunk.z);

            if (hasTop && hasBottom && hasLeft && hasRight) {
                continue;
            }

            double worldX1 = chunk.x * 16.0;
            double worldZ1 = chunk.z * 16.0;
            double worldX2 = worldX1 + 16.0;
            double worldZ2 = worldZ1 + 16.0;

            int x1 = (int) Math.floor(offsetX + worldX1 * scale);
            int z1 = (int) Math.floor(offsetZ + worldZ1 * scale);
            int x2 = (int) Math.floor(offsetX + worldX2 * scale);
            int z2 = (int) Math.floor(offsetZ + worldZ2 * scale);

            if (!hasTop) {
                guiGraphics.fill(x1, z1, x2, z1 + borderThickness, borderColor);
            }
            if (!hasBottom) {
                guiGraphics.fill(x1, z2 - borderThickness, x2, z2, borderColor);
            }
            if (!hasLeft) {
                guiGraphics.fill(x1, z1, x1 + borderThickness, z2, borderColor);
            }
            if (!hasRight) {
                guiGraphics.fill(x2 - borderThickness, z1, x2, z2, borderColor);
            }
        }
    }

    public static void renderClaimName(GuiGraphics guiGraphics, RecruitsClaim claim, double offsetX, double offsetZ, double scale) {
        if (claim.getClaimedChunks().isEmpty() || scale < 1.0) return;

        boolean explored = !ClientManager.configFogOfWarEnabled || isAdminCreative() || isClaimExplored(claim);

        Font font = Minecraft.getInstance().font;
        String name = explored ? claim.getName() : "???";
        int nameColor = explored ? 0xFFFFFF : 0x888888;

        ChunkPos coreChunk = claim.getCenter();

        double centerWorldX;
        double centerWorldZ;

        // Nombre del claim en el Core Chunk.
        if (coreChunk != null && claim.containsChunk(coreChunk)) {
            centerWorldX = coreChunk.getMinBlockX() + 8.0;
            centerWorldZ = coreChunk.getMinBlockZ() + 8.0;
        } else {
            // Fallback: centro geométrico del claim.
            int minX = Integer.MAX_VALUE;
            int maxX = Integer.MIN_VALUE;
            int minZ = Integer.MAX_VALUE;
            int maxZ = Integer.MIN_VALUE;

            for (ChunkPos pos : claim.getClaimedChunks()) {
                minX = Math.min(minX, pos.x);
                maxX = Math.max(maxX, pos.x);
                minZ = Math.min(minZ, pos.z);
                maxZ = Math.max(maxZ, pos.z);
            }

            centerWorldX = (minX + maxX + 1) * 16.0 / 2.0;
            centerWorldZ = (minZ + maxZ + 1) * 16.0 / 2.0;
        }

        double pixelX = offsetX + centerWorldX * scale;
        double pixelZ = offsetZ + centerWorldZ * scale;

        float textScale = (float)Math.min(1.0, scale / 1.25);

        int textWidth = font.width(name);
        int textHeight = font.lineHeight;

        PoseStack pose = guiGraphics.pose();
        pose.pushPose();

        // Nombre debajo de la cruz del Core Chunk.
        pose.translate(pixelX - (textWidth * textScale) / 2.0, pixelZ + (textHeight * textScale) * 0.9, 0);
        pose.scale(textScale, textScale, 1.0f);

        guiGraphics.drawString(font, name, 0, 0, nameColor, false);

        pose.popPose();
    }

    public static void renderNodeType(GuiGraphics guiGraphics, RecruitsClaim claim, double offsetX, double offsetZ, double scale) {
        if (claim.getClaimedChunks().isEmpty() || scale < 1.0) return;

        boolean explored = !ClientManager.configFogOfWarEnabled || isAdminCreative() || isClaimExplored(claim);
        if (!explored) return;

        Map<String, List<ChunkPos>> nodes = claim.getProductionNodeChunks();

        if (nodes == null || nodes.isEmpty()) {
            renderSingleNodeType(guiGraphics, claim, claim.getNodeType(), null, offsetX, offsetZ, scale, 0);
            return;
        }

        Map<String, Integer> labelsPerChunk = new HashMap<>();

        for (Map.Entry<String, List<ChunkPos>> entry : nodes.entrySet()) {
            String nodeType = entry.getKey();
            List<ChunkPos> chunks = entry.getValue();

            if (chunks == null || chunks.isEmpty()) continue;

            for (ChunkPos chunk : chunks) {
                if (chunk == null || !claim.containsChunk(chunk)) continue;

                String chunkKey = chunk.x + "," + chunk.z;
                int indexInChunk = labelsPerChunk.getOrDefault(chunkKey, 0);
                labelsPerChunk.put(chunkKey, indexInChunk + 1);

                renderSingleNodeType(guiGraphics, claim, nodeType, chunk, offsetX, offsetZ, scale, indexInChunk);
            }
        }
    }

    private static void renderSingleNodeType(
            GuiGraphics guiGraphics,
            RecruitsClaim claim,
            String nodeType,
            ChunkPos nodeChunk,
            double offsetX,
            double offsetZ,
            double scale,
            int indexInChunk
    ) {
        double centerWorldX;
        double centerWorldZ;

        if (nodeChunk != null && claim.containsChunk(nodeChunk)) {
            centerWorldX = nodeChunk.getMinBlockX() + 8.0;
            centerWorldZ = nodeChunk.getMinBlockZ() + 8.0;
        } else {
            int minX = Integer.MAX_VALUE;
            int maxX = Integer.MIN_VALUE;
            int minZ = Integer.MAX_VALUE;
            int maxZ = Integer.MIN_VALUE;

            for (ChunkPos pos : claim.getClaimedChunks()) {
                minX = Math.min(minX, pos.x);
                maxX = Math.max(maxX, pos.x);
                minZ = Math.min(minZ, pos.z);
                maxZ = Math.max(maxZ, pos.z);
            }

            centerWorldX = (minX + maxX + 1) * 16.0 / 2.0;
            centerWorldZ = (minZ + maxZ + 1) * 16.0 / 2.0;
        }

        double pixelX = offsetX + centerWorldX * scale;
        double pixelZ = offsetZ + centerWorldZ * scale;

        ResourceLocation icon = getNodeIcon(nodeType);

        if (icon == null) {
            renderGenericNodeText(guiGraphics, nodeType, pixelX, pixelZ, scale, indexInChunk);
            return;
        }

        /*
         * El icono escala con el zoom, pero con límite:
         * - no desaparece al alejar
         * - no se vuelve gigante al acercar
         */
        float iconScale = (float) Math.max(0.45, Math.min(0.85, scale / 1.4));

        double iconScreenSize = NODE_ICON_DRAW_SIZE * iconScale;
        double stackedOffset = indexInChunk * (iconScreenSize + 2.0);

        PoseStack pose = guiGraphics.pose();
        pose.pushPose();

        pose.translate(
                pixelX - iconScreenSize / 2.0,
                pixelZ - iconScreenSize / 2.0 + stackedOffset,
                0
        );
        pose.scale(iconScale, iconScale, 1.0f);

        /*
         * Dibuja una imagen 1024x1024 reducida a 16x16 en pantalla.
         */
        guiGraphics.blit(
                icon,
                0,
                0,
                NODE_ICON_DRAW_SIZE,
                NODE_ICON_DRAW_SIZE,
                0.0F,
                0.0F,
                NODE_ICON_TEXTURE_SIZE,
                NODE_ICON_TEXTURE_SIZE,
                NODE_ICON_TEXTURE_SIZE,
                NODE_ICON_TEXTURE_SIZE
        );

        pose.popPose();
    }

    private static ResourceLocation getNodeIcon(String nodeType) {
        if (nodeType == null) return null;

        return switch (nodeType.toUpperCase()) {
            case "IRON" -> NODE_ICON_IRON;
            case "FOOD" -> NODE_ICON_FOOD;
            case "WOOD" -> NODE_ICON_WOOD;
            case "GOLD" -> NODE_ICON_GOLD;
            case "STONE" -> NODE_ICON_STONE;

            /*
             * GENERIC se queda en texto plano, como pediste.
             */
            case "GENERIC" -> null;

            default -> null;
        };
    }

    private static void renderGenericNodeText(
            GuiGraphics guiGraphics,
            String nodeType,
            double pixelX,
            double pixelZ,
            double scale,
            int indexInChunk
    ) {
        Font font = Minecraft.getInstance().font;

        String label = getNodeTypeLabel(nodeType);
        int labelColor = getNodeTypeColor(nodeType);

        float textScale = (float) Math.max(0.45, Math.min(0.75, scale / 1.65));

        int textWidth = font.width(label);
        int textHeight = font.lineHeight;

        double stackedOffset = indexInChunk * (textHeight * textScale + 2.0);

        PoseStack pose = guiGraphics.pose();
        pose.pushPose();

        pose.translate(
                pixelX - (textWidth * textScale) / 2.0,
                pixelZ + stackedOffset,
                0
        );

        pose.scale(textScale, textScale, 1.0f);

        guiGraphics.drawString(font, label, 0, 0, labelColor, false);

        pose.popPose();
    }

    private static String getNodeTypeLabel(String nodeType) {
        if (nodeType == null) return "[GENERIC]";

        return switch (nodeType.toUpperCase()) {
            case "IRON" -> "[MINA]";
            case "FOOD" -> "[GRANJA]";
            case "WOOD" -> "[MADERA]";
            case "GOLD" -> "[ORO]";
            case "STONE" -> "[PIEDRA]";
            case "GENERIC" -> "[GENERICO]";
            default -> "[" + nodeType.toUpperCase() + "]";
        };
    }

    private static int getNodeTypeColor(String nodeType) {
        if (nodeType == null) return 0xDDDDDD;

        return switch (nodeType.toUpperCase()) {
            case "IRON" -> 0xD8D8D8;
            case "FOOD" -> 0x55FF55;
            case "WOOD" -> 0xD49A5B;
            case "GOLD" -> 0xFFD700;
            case "STONE" -> 0xAAAAAA;
            case "GENERIC" -> 0xCCCCCC;
            default -> 0xFFFFFF;
        };
    }

    public static int getClaimColor(RecruitsClaim claim) {
        if (claim.getOwnerFaction() == null) return 0xFF888888;

        byte colorKey = claim.getOwnerFaction().getUnitColor();
        return FactionEditScreen.unitColors.get(colorKey).getRGB();
    }

    public static RecruitsClaim getClaimAtPosition(double mouseX, double mouseY, double offsetX, double offsetZ, double scale) {
        double worldX = (mouseX - offsetX) / scale;
        double worldZ = (mouseY - offsetZ) / scale;

        int chunkX = (int)Math.floor(worldX / 16);
        int chunkZ = (int)Math.floor(worldZ / 16);
        ChunkPos mouseChunk = new ChunkPos(chunkX, chunkZ);

        for (RecruitsClaim claim : ClientManager.recruitsClaims) {
            if (claim.containsChunk(mouseChunk)) {
                return claim;
            }
        }

        return null;
    }

    public static void renderBufferZone(GuiGraphics guiGraphics, double offsetX, double offsetZ, double scale) {
        if (ClientManager.ownFaction == null) return;
        Set<String> renderedBufferChunks = new HashSet<>();
        int bufferColor = 0x44FF4444;

        Set<String> ownClaimedChunks = new HashSet<>();
        for (RecruitsClaim claim : ClientManager.recruitsClaims) {
            if (claim.getOwnerFaction() != null && claim.getOwnerFaction().getStringID().equals(ClientManager.ownFaction.getStringID())) {
                for (ChunkPos chunk : claim.getClaimedChunks()) {
                    ownClaimedChunks.add(chunk.x + "," + chunk.z);
                }
            }
        }

        for (RecruitsClaim foreignClaim : ClientManager.recruitsClaims) {
            if (foreignClaim.getOwnerFaction() == null || foreignClaim.getOwnerFaction().getStringID().equals(ClientManager.ownFaction.getStringID())) {
                continue;
            }

            for (ChunkPos claimChunk : foreignClaim.getClaimedChunks()) {
                for (int dx = -3; dx <= 3; dx++) {
                    for (int dz = -3; dz <= 3; dz++) {

                        if (dx == 0 && dz == 0) continue;

                        int bufferX = claimChunk.x + dx;
                        int bufferZ = claimChunk.z + dz;
                        String chunkKey = bufferX + "," + bufferZ;

                        if (renderedBufferChunks.contains(chunkKey)) continue;

                        if (ownClaimedChunks.contains(chunkKey)) continue;

                        renderedBufferChunks.add(chunkKey);

                        ChunkPos bufferChunk = new ChunkPos(bufferX, bufferZ);
                        renderChunk(guiGraphics, bufferChunk, bufferColor, offsetX, offsetZ, scale);
                    }
                }
            }
        }
    }

    public static void renderAreaPreview(GuiGraphics guiGraphics, List<ChunkPos> areaChunks, double offsetX, double offsetZ, double scale) {
        if (areaChunks == null || areaChunks.isEmpty()) return;

        int previewColor = 0x33FFFFFF;

        for (ChunkPos chunk : areaChunks) {
            renderChunk(guiGraphics, chunk, previewColor, offsetX, offsetZ, scale);
        }
    }


}
