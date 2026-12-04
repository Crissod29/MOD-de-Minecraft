package com.utsc.vigianocturno.ui;

import com.utsc.vigianocturno.eventos.GestorEventos;
import com.utsc.vigianocturno.ia.Celda;
import com.utsc.vigianocturno.ia.ResultadoRuta;
import com.utsc.vigianocturno.ia.ZonaRiesgo;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.util.math.Box;

public class MinimapaHud {

    public void render(DrawContext ctx, GestorEventos gestor) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || client.options.hudHidden) return;

        int size = 116;
        int x0 = 10;
        int y0 = 10;
        int cx = x0 + size / 2;
        int cy = y0 + size / 2;
        double escala = 1.6;

        // Fondo y marco del radar
        ctx.fill(x0, y0, x0 + size, y0 + size, 0xBB10141C);
        ctx.drawBorder(x0, y0, size, size, 0xFF4A5568);

        double px = client.player.getX();
        double pz = client.player.getZ();

        // 1. Zonas de riesgo calculadas
        for (ZonaRiesgo z : gestor.getZonasVigentes()) {
            int zx = cx + (int) ((z.centroX - px) * escala);
            int zy = cy + (int) ((z.centroZ - pz) * escala);
            int rPx = Math.max(2, (int) (z.radioInfluencia * escala));
            int color = (z.nivel.colorArgb & 0x00FFFFFF) | (z.esPrediccion ? 0x33000000 : 0x66000000);
            ctx.fill(zx - rPx, zy - rPx, zx + rPx, zy + rPx, color);
        }

        // 2. Ruta activa (A*)
        ResultadoRuta ruta = gestor.getRutaVigente();
        if (ruta.esValida()) {
            int colorRuta = ruta.modoEmergencia ? 0xFFFF1744 : 0xFF00E5FF;
            for (Celda c : ruta.celdas) {
                int rx = cx + (int) (((c.x + 0.5) - px) * escala);
                int ry = cy + (int) (((c.z + 0.5) - pz) * escala);
                if (rx >= x0 + 1 && rx <= x0 + size - 2 && ry >= y0 + 1 && ry <= y0 + size - 2) {
                    ctx.fill(rx - 1, ry - 1, rx + 2, ry + 2, colorRuta);
                }
            }
        }

        // 3. Monstruos hostiles reales cargados cerca del jugador
        double rangoRadar = (size / 2.0) / escala;
        Box areaBusqueda = new Box(
                px - rangoRadar, client.player.getY() - 12, pz - rangoRadar,
                px + rangoRadar, client.player.getY() + 12, pz + rangoRadar
        );
        for (Entity e : client.world.getOtherEntities(client.player, areaBusqueda, ent -> ent instanceof HostileEntity && ent.isAlive())) {
            int mx = cx + (int) ((e.getX() - px) * escala);
            int my = cy + (int) ((e.getZ() - pz) * escala);
            if (mx >= x0 + 2 && mx <= x0 + size - 3 && my >= y0 + 2 && my <= y0 + size - 3) {
                ctx.fill(mx - 2, my - 2, mx + 2, my + 2, 0xFFFF3D00);
            }
        }

        // 4. Marcador de destino + distancia en bloques
        String infoDistancia = "";
        Celda dest = gestor.getDestino();
        if (dest != null) {
            double dxWorld = (dest.x + 0.5) - px;
            double dzWorld = (dest.z + 0.5) - pz;
            double distBloques = Math.hypot(dxWorld, dzWorld);
            infoDistancia = " §7(" + (int) distBloques + "m)";

            int rawDx = cx + (int) (dxWorld * escala);
            int rawDy = cy + (int) (dzWorld * escala);
            int dx = Math.clamp(rawDx, x0 + 5, x0 + size - 6);
            int dy = Math.clamp(rawDy, y0 + 5, y0 + size - 6);

            // Contorno oscuro exterior
            ctx.fill(dx - 5, dy - 3, dx + 6, dy + 4, 0xCC090D16);
            ctx.fill(dx - 3, dy - 5, dx + 4, dy + 6, 0xCC090D16);

            // Anillo exterior estilo waypoint GTA (verde/cian brillante)
            ctx.fill(dx - 4, dy - 2, dx + 5, dy + 3, 0xFF76FF03);
            ctx.fill(dx - 2, dy - 4, dx + 3, dy + 5, 0xFF76FF03);

            // Hueco interior oscuro para formar el aro
            ctx.fill(dx - 3, dy - 2, dx + 4, dy + 3, 0xFF10141C);
            ctx.fill(dx - 2, dy - 3, dx + 3, dy + 4, 0xFF10141C);

            // Punto central del waypoint
            ctx.fill(dx - 1, dy - 1, dx + 2, dy + 2, 0xFFFFEB3B);
        }

        // 5. Indicador estilo GTA (flecha/triángulo blanco + cono de visión sutil)
        double yawRad = Math.toRadians(client.player.getYaw());
        double fwdX = -Math.sin(yawRad);
        double fwdZ = Math.cos(yawRad);
        double rightX = -fwdZ;
        double rightZ = fwdX;

        for (int dist = 2; dist <= 13; dist++) {
            int anchoCono = Math.max(1, dist / 3);
            for (int lat = -anchoCono; lat <= anchoCono; lat++) {
                int vx = cx + (int) Math.round(fwdX * dist + rightX * lat);
                int vy = cy + (int) Math.round(fwdZ * dist + rightZ * lat);
                if (vx > x0 && vx < x0 + size - 1 && vy > y0 && vy < y0 + size - 1) {
                    ctx.fill(vx, vy, vx + 1, vy + 1, 0x28FFFFFF);
                }
            }
        }

        for (double f = -4.0; f <= 7.0; f += 0.5) {
            double mitadBase = (f <= 0) ? (4.5 - (f + 4.0) * 0.5) : Math.max(0.0, 2.5 - (f - 1.0) * 0.45);
            for (double r = -mitadBase; r <= mitadBase; r += 0.5) {
                int bx = cx + (int) Math.round(fwdX * f + rightX * r);
                int by = cy + (int) Math.round(fwdZ * f + rightZ * r);
                ctx.fill(bx - 1, by - 1, bx + 2, by + 2, 0xCC0D1117);
            }
        }

        for (double f = -3.0; f <= 6.0; f += 0.5) {
            double mitadBase = (f <= 0) ? (3.5 - (f + 3.0) * 0.45) : Math.max(0.0, 2.0 - (f - 1.0) * 0.4);
            for (double r = -mitadBase; r <= mitadBase; r += 0.5) {
                int pxArrow = cx + (int) Math.round(fwdX * f + rightX * r);
                int pyArrow = cy + (int) Math.round(fwdZ * f + rightZ * r);
                ctx.fill(pxArrow, pyArrow, pxArrow + 1, pyArrow + 1, 0xFFFFFFFF);
            }
        }

        // Referencias cardinales compactas en los bordes del cuadro
        TextRenderer tr = client.textRenderer;
        ctx.drawTextWithShadow(tr, "§7N", cx - 2, y0 + 2, 0xFFFFFF);
        ctx.drawTextWithShadow(tr, "§7S", cx - 2, y0 + size - 9, 0xFFFFFF);

        int ly = y0 + size + 4;
        String estado = ruta.modoEmergencia
                ? "§c[EMERGENCIA -> REFUGIO]" + infoDistancia
                : "§bVigía Nocturno (Guía)" + infoDistancia;
        ctx.drawTextWithShadow(tr, estado, x0, ly, 0xFFFFFF);
        ctx.drawTextWithShadow(tr, "§a■Bajo §e■Med §6■Alto §c■Mob/Crít", x0, ly + 10, 0xFFFFFF);
    }
}