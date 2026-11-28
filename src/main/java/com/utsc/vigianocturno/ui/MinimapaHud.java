package com.utsc.vigianocturno.ui;

import com.utsc.vigianocturno.eventos.GestorEventos;
import com.utsc.vigianocturno.ia.Celda;
import com.utsc.vigianocturno.ia.ResultadoRuta;
import com.utsc.vigianocturno.ia.ZonaRiesgo;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

public class MinimapaHud {

    public void render(DrawContext ctx, GestorEventos gestor) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;

        int size = 110;
        int x0 = 10;
        int y0 = 10;
        int cx = x0 + size / 2;
        int cy = y0 + size / 2;
        double escala = 1.6;

        ctx.fill(x0, y0, x0 + size, y0 + size, 0xAA10141C);
        ctx.drawBorder(x0, y0, size, size, 0xFF4A5568);

        double px = client.player.getX();
        double pz = client.player.getZ();

        for (ZonaRiesgo z : gestor.getZonasVigentes()) {
            int zx = cx + (int) ((z.centroX - px) * escala);
            int zy = cy + (int) ((z.centroZ - pz) * escala);
            int rPx = Math.max(2, (int) (z.radioInfluencia * escala));
            int color = (z.nivel.colorArgb & 0x00FFFFFF) | (z.esPrediccion ? 0x33000000 : 0x66000000);
            ctx.fill(zx - rPx, zy - rPx, zx + rPx, zy + rPx, color);
        }

        ResultadoRuta ruta = gestor.getRutaVigente();
        if (ruta.esValida()) {
            int colorRuta = ruta.modoEmergencia ? 0xFFFF1744 : 0xFF00E5FF;
            for (Celda c : ruta.celdas) {
                int rx = cx + (int) (((c.x + 0.5) - px) * escala);
                int ry = cy + (int) (((c.z + 0.5) - pz) * escala);
                if (rx >= x0 && rx <= x0 + size && ry >= y0 && ry <= y0 + size) {
                    ctx.fill(rx - 1, ry - 1, rx + 2, ry + 2, colorRuta);
                }
            }
        }

        Celda dest = gestor.getDestino();
        if (dest != null) {
            int dx = Math.clamp(cx + (int) ((dest.x - px) * escala), x0 + 2, x0 + size - 3);
            int dy = Math.clamp(cy + (int) ((dest.z - pz) * escala), y0 + 2, y0 + size - 3);
            ctx.fill(dx - 2, dy - 2, dx + 3, dy + 3, 0xFF76FF03);
        }

        ctx.fill(cx - 2, cy - 2, cx + 2, cy + 2, 0xFFFFFFFF);

        TextRenderer tr = client.textRenderer;
        int ly = y0 + size + 4;
        String estado = ruta.modoEmergencia ? "§c[EMERGENCIA -> REFUGIO]" : "§bVigía Nocturno (Guía)";
        ctx.drawTextWithShadow(tr, estado, x0, ly, 0xFFFFFF);
        ctx.drawTextWithShadow(tr, "§a■Bajo §e■Med §6■Alto §c■Crít", x0, ly + 10, 0xFFFFFF);
    }
}