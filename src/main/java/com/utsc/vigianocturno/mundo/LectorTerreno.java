package com.utsc.vigianocturno.mundo;

import com.utsc.vigianocturno.config.ConfiguracionMod;
import com.utsc.vigianocturno.ia.MapaLocal;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.fluid.Fluids;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.LightType;
import net.minecraft.world.World;

public class LectorTerreno {

    public MapaLocal tomarInstantanea(MinecraftClient client, ConfiguracionMod cfg) {
        World world = client.world;
        if (world == null || client.player == null) return new MapaLocal(0, 0, 0, 0);

        BlockPos posJugador = client.player.getBlockPos();
        int mitad = cfg.ventanaTerreno / 2;
        int minX = posJugador.getX() - mitad;
        int maxX = posJugador.getX() + mitad;
        int minZ = posJugador.getZ() - mitad;
        int maxZ = posJugador.getZ() + mitad;

        MapaLocal mapa = new MapaLocal(minX, maxX, minZ, maxZ);
        BlockPos.Mutable cursor = new BlockPos.Mutable();

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                if (!world.getChunkManager().isChunkLoaded(x >> 4, z >> 4)) continue;

                Integer ySuperficie = encontrarYTransitable(world, x, posJugador.getY(), z, cursor);
                if (ySuperficie == null) continue;

                cursor.set(x, ySuperficie, z);
                int luzBloque = world.getLightLevel(LightType.BLOCK, cursor);
                double recargo = (luzBloque == 0) ? cfg.recargoOscuridad : 0.0;

                if (tienePeligroAdyacente(world, x, ySuperficie, z, cursor)) {
                    recargo += cfg.recargoPeligroAdyacente;
                }

                mapa.registrarTransitable(x, ySuperficie, z, recargo);
            }
        }
        return mapa;
    }

    private Integer encontrarYTransitable(World world, int x, int yRef, int z, BlockPos.Mutable pos) {
        for (int dy = 4; dy >= -8; dy--) {
            int y = yRef + dy;
            pos.set(x, y - 1, z);
            BlockState suelo = world.getBlockState(pos);
            if (!suelo.isSolidBlock(world, pos) || suelo.isOf(Blocks.MAGMA_BLOCK)) continue;

            pos.set(x, y, z);
            BlockState pies = world.getBlockState(pos);
            pos.set(x, y + 1, z);
            BlockState cabeza = world.getBlockState(pos);

            if (esEspacioLibreSeguro(world, x, y, z, pies) && esEspacioLibreSeguro(world, x, y + 1, z, cabeza)) {
                return y;
            }
        }
        return null;
    }

    private boolean esEspacioLibreSeguro(World world, int x, int y, int z, BlockState state) {
        if (state.isOf(Blocks.LAVA) || state.isOf(Blocks.FIRE) || state.isOf(Blocks.SOUL_FIRE)) return false;
        if (!state.getFluidState().isEmpty() && state.getFluidState().getFluid() != Fluids.EMPTY) return false;
        return state.getCollisionShape(world, new BlockPos(x, y, z)).isEmpty();
    }

    private boolean tienePeligroAdyacente(World world, int x, int y, int z, BlockPos.Mutable pos) {
        int[][] lados = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] d : lados) {
            int nx = x + d[0];
            int nz = z + d[1];
            pos.set(nx, y, nz);
            if (world.getBlockState(pos).isOf(Blocks.LAVA)) return true;

            boolean sueloCercano = false;
            for (int k = 1; k <= 3; k++) {
                pos.set(nx, y - k, nz);
                if (world.getBlockState(pos).isSolidBlock(world, pos)) {
                    sueloCercano = true;
                    break;
                }
            }
            if (!sueloCercano) return true;
        }
        return false;
    }
}