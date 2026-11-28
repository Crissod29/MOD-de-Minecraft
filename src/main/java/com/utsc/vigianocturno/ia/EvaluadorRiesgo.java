package com.utsc.vigianocturno.ia;

import com.utsc.vigianocturno.config.ConfiguracionMod;
import java.util.ArrayList;
import java.util.List;

public class EvaluadorRiesgo {

    public List<ZonaRiesgo> evaluar(List<DatosMob> mobs, ConfiguracionMod cfg) {
        List<ZonaRiesgo> zonas = new ArrayList<>();
        for (DatosMob mob : mobs) {
            double pesoBase = cfg.pesosBase.getOrDefault(mob.tipo.name(), 3.0);
            double radioBase = cfg.radiosBase.getOrDefault(mob.tipo.name(), 3.0);

            double f = 1.0;
            if (mob.sigueJugador) f *= 1.5;
            if (mob.tipo.esTirador && mob.lineaDeVista) f *= 1.3;

            double w = pesoBase * f;
            double R = radioBase * (1.0 + 0.5 * (f - 1.0));
            double rNucleo = cfg.factorNucleoProhibido * R;

            NivelAgresividad nivel = clasificar(w, mob);

            // Zona actual
            zonas.add(new ZonaRiesgo(mob.x, mob.z, w, R, rNucleo, nivel, false));

            // Zona predicha a 20 ticks (1 segundo) con mitad de peso
            double predX = mob.x + mob.vx * 20.0;
            double predZ = mob.z + mob.vz * 20.0;
            zonas.add(new ZonaRiesgo(predX, predZ, w * 0.5, R, rNucleo * 0.8, nivel, true));
        }
        return zonas;
    }

    private NivelAgresividad clasificar(double pesoAjustado, DatosMob mob) {
        if ((mob.tipo == TipoMob.CREEPER && mob.sigueJugador) || pesoAjustado >= 7.5) {
            return NivelAgresividad.CRITICO;
        } else if (pesoAjustado >= 5.0 || (mob.tipo.esTirador && mob.lineaDeVista)) {
            return NivelAgresividad.ALTO;
        } else if (pesoAjustado >= 3.2 || mob.sigueJugador) {
            return NivelAgresividad.MEDIO;
        }
        return NivelAgresividad.BAJO;
    }
}