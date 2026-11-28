package com.utsc.vigianocturno.mundo;

import com.utsc.vigianocturno.ia.DatosMob;
import com.utsc.vigianocturno.ia.TipoMob;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.*;
import net.minecraft.util.math.Vec3d;

import java.util.*;

public class DetectorMobs {
    private final Map<Integer, Vec3d> posicionesPrevias = new HashMap<>();

    public List<DatosMob> detectar(MinecraftClient client, int radioBloques) {
        List<DatosMob> resultado = new ArrayList<>();
        if (client.world == null || client.player == null) return resultado;

        Set<Integer> idsVivosEnRango = new HashSet<>();
        double radioSq = (double) radioBloques * radioBloques;

        for (Entity entidad : client.world.getEntities()) {
            if (!(entidad instanceof HostileEntity hostil) || !hostil.isAlive()) continue;
            if (hostil.squaredDistanceTo(client.player) > radioSq) continue;

            int id = hostil.getId();
            idsVivosEnRango.add(id);

            Vec3d actual = hostil.getPos();
            Vec3d previa = posicionesPrevias.get(id);
            double vx = (previa != null) ? (actual.x - previa.x) : 0.0;
            double vz = (previa != null) ? (actual.z - previa.z) : 0.0;
            posicionesPrevias.put(id, actual);

            boolean sigueJugador = hostil.getTarget() == client.player
                    || (hostil.isAttacking() && hostil.squaredDistanceTo(client.player) < 256.0);
            boolean lineaDeVista = hostil.canSee(client.player);

            resultado.add(new DatosMob(
                    id,
                    mapearTipo(hostil),
                    actual.x, actual.y, actual.z,
                    vx, vz,
                    sigueJugador,
                    lineaDeVista
            ));
        }

        posicionesPrevias.keySet().retainAll(idsVivosEnRango);
        return resultado;
    }

    private TipoMob mapearTipo(HostileEntity e) {
        if (e instanceof CreeperEntity) return TipoMob.CREEPER;
        if (e instanceof AbstractSkeletonEntity) return TipoMob.ESQUELETO;
        if (e instanceof WitchEntity) return TipoMob.BRUJA;
        if (e instanceof SpiderEntity) return TipoMob.ARANA;
        if (e instanceof ZombieEntity) return TipoMob.ZOMBI;
        if (e instanceof EndermanEntity) return TipoMob.ENDERMAN;
        return TipoMob.OTRO;
    }
}