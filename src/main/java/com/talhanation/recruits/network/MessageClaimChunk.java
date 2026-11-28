package com.talhanation.recruits.network;

import com.talhanation.recruits.ClaimEvents;
import com.talhanation.recruits.FactionEvents;
import com.talhanation.recruits.config.RecruitsServerConfig;
import com.talhanation.recruits.world.RecruitsClaim;
import com.talhanation.recruits.world.RecruitsFaction;
import de.maxhenkel.corelib.net.Message;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.network.NetworkEvent;

/**
 * SiegeGlory: ampliar un claim con un chunk, validado y cobrado en el servidor.
 *
 * Reglas (las mismas que el mapa de Recruits): chunk libre, pegado a un claim de tu facción,
 * fuera de la zona de seguridad de otras facciones, a 4 chunks como mucho del jugador,
 * claim por debajo de MAX_SIZE, solo líder de facción o del claim.
 *
 * Coste: si la facción tiene créditos, gasta uno. Si no, paga ChunkCost y recibe
 * ChunksPerPayment - 1 créditos para los siguientes chunks.
 *
 * No recalcula el centro del claim: el Core Chunk de SiegeGlory se queda donde está el estandarte.
 */
public class MessageClaimChunk implements Message<MessageClaimChunk> {

    private int chunkX;
    private int chunkZ;

    public MessageClaimChunk() {
    }

    public MessageClaimChunk(ChunkPos pos) {
        this.chunkX = pos.x;
        this.chunkZ = pos.z;
    }

    public Dist getExecutingSide() {
        return Dist.DEDICATED_SERVER;
    }

    public void executeServerSide(NetworkEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player == null) return;
        if (!RecruitsServerConfig.AllowClaiming.get()) return;
        if (player.level().dimension() != Level.OVERWORLD) return;
        if (ClaimEvents.recruitsClaimManager == null || FactionEvents.recruitsFactionManager == null) return;
        if (player.getTeam() == null) return;

        ServerLevel level = (ServerLevel) player.level();
        RecruitsFaction faction = FactionEvents.recruitsFactionManager.getFactionByStringID(player.getTeam().getName());
        if (faction == null) return;

        ChunkPos pos = new ChunkPos(chunkX, chunkZ);
        String error = validate(player, faction, pos);
        if (error != null) {
            player.sendSystemMessage(Component.literal("§c" + error));
            return;
        }
        RecruitsClaim claim = ownNeighborClaim(faction, pos);

        // ¿Puede pagar? (con créditos no hace falta)
        boolean useCredit = faction.getChunkCredits() > 0;
        boolean free = player.isCreative() && player.hasPermissions(2);
        int cost = RecruitsServerConfig.ChunkCost.get();
        if (!useCredit && !free) {
            int money = FactionEvents.playerGetEmeraldsInInventory(player, FactionEvents.getCurrency().getItem());
            if (money < cost) {
                player.sendSystemMessage(Component.literal("§cNo tienes suficiente dinero: hacen falta " + cost + "."));
                return;
            }
        }

        // Ampliar. ClaimEvent.Updated es cancelable: si alguien lo cancela, se deshace y no se cobra.
        claim.addChunk(pos);
        ClaimEvents.recruitsClaimManager.addOrUpdateClaim(level, claim);
        if (ClaimEvents.recruitsClaimManager.getClaim(pos) != claim) {
            claim.removeChunk(pos);
            player.sendSystemMessage(Component.literal("§cNo se ha podido reclamar el chunk."));
            return;
        }

        // Cobrar
        if (useCredit) {
            faction.setChunkCredits(faction.getChunkCredits() - 1);
        } else {
            if (!free) FactionEvents.doPayment(player, cost);
            faction.setChunkCredits(RecruitsServerConfig.ChunksPerPayment.get() - 1);
        }

        ClaimEvents.recruitsClaimManager.save(level);
        FactionEvents.recruitsFactionManager.save(level); // también envía los créditos a los clientes

        int left = faction.getChunkCredits();
        player.sendSystemMessage(Component.literal(left > 0
                ? "§aChunk reclamado. Quedan §f" + left + "§a chunk(s) gratis para tu facción."
                : "§aChunk reclamado."));
    }

    /** null si se puede reclamar; si no, el motivo. */
    private static String validate(ServerPlayer player, RecruitsFaction faction, ChunkPos pos) {
        if (ClaimEvents.recruitsClaimManager.getClaim(pos) != null) return "Ese chunk ya está reclamado.";

        ChunkPos playerChunk = player.chunkPosition();
        if (Math.abs(playerChunk.x - pos.x) > 4 || Math.abs(playerChunk.z - pos.z) > 4) {
            return "Estás demasiado lejos de ese chunk.";
        }

        RecruitsClaim claim = ownNeighborClaim(faction, pos);
        if (claim == null) return "El chunk tiene que tocar un territorio de tu facción.";
        if (claim.getClaimedChunks().size() >= RecruitsClaim.MAX_SIZE) return "Ese territorio ya tiene el máximo de chunks.";

        boolean factionLeader = player.getUUID().equals(faction.getTeamLeaderUUID());
        boolean claimLeader = claim.getPlayerInfo() != null && player.getUUID().equals(claim.getPlayerInfo().getUUID());
        if (!factionLeader && !claimLeader) return "Solo el líder de la facción o del territorio puede ampliarlo.";

        if (isInBufferZone(pos, faction)) return "Ese chunk está demasiado cerca de otra facción.";
        return null;
    }

    /** Claim de la facción que toca el chunk por un lado, o null. */
    private static RecruitsClaim ownNeighborClaim(RecruitsFaction faction, ChunkPos pos) {
        ChunkPos[] neighbors = {
                new ChunkPos(pos.x + 1, pos.z), new ChunkPos(pos.x - 1, pos.z),
                new ChunkPos(pos.x, pos.z + 1), new ChunkPos(pos.x, pos.z - 1)
        };
        for (ChunkPos n : neighbors) {
            RecruitsClaim c = ClaimEvents.recruitsClaimManager.getClaim(n);
            if (c != null && c.getOwnerFaction() != null && faction.getStringID().equals(c.getOwnerFactionStringID())) {
                return c;
            }
        }
        return null;
    }

    /** Misma zona de seguridad que el mapa: a 3 chunks o menos de un claim de otra facción. */
    private static boolean isInBufferZone(ChunkPos pos, RecruitsFaction faction) {
        for (RecruitsClaim other : ClaimEvents.recruitsClaimManager.getAllClaims()) {
            if (other.getOwnerFaction() == null || faction.getStringID().equals(other.getOwnerFactionStringID())) continue;
            for (ChunkPos c : other.getClaimedChunks()) {
                int dx = Math.abs(pos.x - c.x);
                int dz = Math.abs(pos.z - c.z);
                if (dx <= 3 && dz <= 3 && !(dx == 0 && dz == 0)) return true;
            }
        }
        return false;
    }

    public MessageClaimChunk fromBytes(FriendlyByteBuf buf) {
        this.chunkX = buf.readInt();
        this.chunkZ = buf.readInt();
        return this;
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(chunkX);
        buf.writeInt(chunkZ);
    }
}
