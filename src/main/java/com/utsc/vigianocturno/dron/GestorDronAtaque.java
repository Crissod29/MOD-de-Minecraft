package com.utsc.vigianocturno.dron;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.AffineTransformation;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.*;

public class GestorDronAtaque {

    private static final double RANGO_DETECCION = 18.0;
    private static final double RANGO_ATAQUE = 6.5;
    private static final float DANO_POR_RAFAGA = 4.0f;
    private static final int COOLDOWN_ATAQUE_TICKS = 14;

    private static final String[] FRASES_AVISTAMIENTO = {
            "Enemy spotted! Engaging hostile.",
            "Hostile sighted! Target locked.",
            "Enemy visual! Opening fire.",
            "Hostile in sight! Moving to engage."
    };

    private static final String[] FRASES_BAJA = {
            "Tango down.",
            "Hostile neutralized.",
            "Target eliminated."
    };

    private static class PiezaDron {
        final UUID uuid;
        final Vector3f offsetLocal;
        final Vector3f escalaLocal;
        final boolean esRotor;
        final boolean esAspaCruzada;

        PiezaDron(UUID uuid, Vector3f offsetLocal, Vector3f escalaLocal, boolean esRotor, boolean esAspaCruzada) {
            this.uuid = uuid;
            this.offsetLocal = offsetLocal;
            this.escalaLocal = escalaLocal;
            this.esRotor = esRotor;
            this.esAspaCruzada = esAspaCruzada;
        }
    }

    private boolean activo = false;
    private UUID idPropietario = null;
    private UUID idObjetivoActual = null;
    private Vec3d posDron = Vec3d.ZERO;
    private int tickContador = 0;
    private int cooldownAtaque = 0;
    private int indiceFrase = 0;

    private final List<PiezaDron> piezas = new ArrayList<>();

    public boolean alternar(ServerPlayerEntity player) {
        if (activo) {
            desactivar(player);
            return false;
        } else {
            activar(player);
            return true;
        }
    }

    public void activar(ServerPlayerEntity player) {
        if (activo && idPropietario != null && idPropietario.equals(player.getUuid())) {
            enviarRadio(player, "§e[RADIO - DRON] §fAttack drone is already active.");
            return;
        }

        this.activo = true;
        this.idPropietario = player.getUuid();
        this.idObjetivoActual = null;
        this.cooldownAtaque = 0;
        this.posDron = player.getPos().add(0.0, 2.4, 0.0);

        if (player.getServerWorld() instanceof ServerWorld world) {
            limpiarPiezas(world);
            construirModeloDron(world, posDron);
            world.playSound(null, posDron.x, posDron.y, posDron.z,
                    SoundEvents.ENTITY_PHANTOM_FLAP, SoundCategory.PLAYERS, 1.0f, 1.35f);
        }

        enviarRadio(player, "§6[RADIO - DRON] §eRecon drone deployed. Hunting hostiles!");
    }

    public void desactivar(ServerPlayerEntity player) {
        boolean estabaActivo = this.activo;
        this.activo = false;
        this.idObjetivoActual = null;

        if (player != null && player.getServerWorld() instanceof ServerWorld world) {
            limpiarPiezas(world);
            if (estabaActivo) {
                world.playSound(null, posDron.x, posDron.y, posDron.z,
                        SoundEvents.BLOCK_BEACON_DEACTIVATE, SoundCategory.PLAYERS, 0.8f, 1.2f);
                enviarRadio(player, "§7[RADIO - DRON] §fAttack drone RTB. Stand down.");
            }
        }
        piezas.clear();
        idPropietario = null;
    }

    public void onServerTick(MinecraftServer server) {
        if (!activo || idPropietario == null) return;

        ServerPlayerEntity player = server.getPlayerManager().getPlayer(idPropietario);
        if (player == null || !player.isAlive()) {
            activo = false;
            idPropietario = null;
            return;
        }

        ServerWorld world = player.getServerWorld();
        tickContador++;
        if (cooldownAtaque > 0) cooldownAtaque--;

        HostileEntity objetivo = buscarObjetivo(world, player);

        if (objetivo != null) {
            if (!objetivo.getUuid().equals(idObjetivoActual)) {
                idObjetivoActual = objetivo.getUuid();
                String frase = FRASES_AVISTAMIENTO[indiceFrase % FRASES_AVISTAMIENTO.length];
                indiceFrase++;
                enviarRadio(player, "§c[RADIO - DRON] §f\"" + frase + "\" §7(" + objetivo.getName().getString() + ")");
                world.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), SoundCategory.PLAYERS, 0.9f, 1.6f);
            }

            Vec3d destinoVuelo = objetivo.getPos().add(0.0, objetivo.getHeight() + 1.15, 0.0);
            posDron = posDron.lerp(destinoVuelo, 0.22);

            if (posDron.distanceTo(objetivo.getPos().add(0, objetivo.getHeight() * 0.6, 0)) <= RANGO_ATAQUE && cooldownAtaque == 0) {
                atacarObjetivo(world, player, objetivo);
                cooldownAtaque = COOLDOWN_ATAQUE_TICKS;

                if (!objetivo.isAlive()) {
                    String baja = FRASES_BAJA[indiceFrase % FRASES_BAJA.length];
                    enviarRadio(player, "§a[RADIO - DRON] §f\"" + baja + "\"");
                    idObjetivoActual = null;
                }
            }
        } else {
            idObjetivoActual = null;
            double angulo = tickContador * 0.08;
            Vec3d orbita = player.getPos().add(
                    Math.cos(angulo) * 2.2,
                    2.3 + Math.sin(tickContador * 0.12) * 0.2,
                    Math.sin(angulo) * 2.2
            );
            posDron = posDron.lerp(orbita, 0.15);
        }

        actualizarTransformacionDron(world, objetivo);
    }

    private HostileEntity buscarObjetivo(ServerWorld world, ServerPlayerEntity player) {
        if (idObjetivoActual != null) {
            var ent = world.getEntity(idObjetivoActual);
            if (ent instanceof HostileEntity h && h.isAlive() && h.squaredDistanceTo(player) <= RANGO_DETECCION * RANGO_DETECCION) {
                return h;
            }
        }

        Box box = player.getBoundingBox().expand(RANGO_DETECCION, 8.0, RANGO_DETECCION);
        List<HostileEntity> hostiles = world.getEntitiesByClass(
                HostileEntity.class,
                box,
                LivingEntity::isAlive
        );
        if (hostiles.isEmpty()) return null;

        hostiles.sort(Comparator.comparingDouble(h -> h.squaredDistanceTo(posDron)));
        return hostiles.get(0);
    }

    private void atacarObjetivo(ServerWorld world, ServerPlayerEntity player, HostileEntity objetivo) {
        Vec3d inicio = posDron;
        Vec3d fin = objetivo.getPos().add(0.0, objetivo.getHeight() * 0.55, 0.0);

        int pasos = 10;
        for (int i = 0; i <= pasos; i++) {
            double t = i / (double) pasos;
            double px = inicio.x + (fin.x - inicio.x) * t;
            double py = inicio.y + (fin.y - inicio.y) * t;
            double pz = inicio.z + (fin.z - inicio.z) * t;
            world.spawnParticles(ParticleTypes.CRIT, px, py, pz, 1, 0.02, 0.02, 0.02, 0.01);
        }
        world.spawnParticles(ParticleTypes.SMOKE, fin.x, fin.y, fin.z, 6, 0.25, 0.25, 0.25, 0.02);

        world.playSound(null, posDron.x, posDron.y, posDron.z,
                SoundEvents.ENTITY_ARROW_SHOOT, SoundCategory.PLAYERS, 0.9f, 1.45f);

        objetivo.damage(world.getDamageSources().playerAttack(player), DANO_POR_RAFAGA);
    }

    private void construirModeloDron(ServerWorld world, Vec3d base) {
        BlockState camuflajeClaro = Blocks.SMOOTH_SANDSTONE.getDefaultState();
        BlockState camuflajeMedio = Blocks.TERRACOTTA.getDefaultState();
        BlockState camuflajeOscuro = Blocks.BROWN_TERRACOTTA.getDefaultState();
        BlockState negroMate = Blocks.DEEPSLATE_TILES.getDefaultState();
        BlockState aroNegro = Blocks.POLISHED_BLACKSTONE.getDefaultState();
        BlockState lenteOscura = Blocks.OBSIDIAN.getDefaultState();
        BlockState aspa = Blocks.IRON_BLOCK.getDefaultState();

        // Fuselaje central aerodinámico estilo camuflaje desértico (eje +Z hacia el frente)
        agregarPieza(world, base, camuflajeClaro,
                new Vector3f(-0.18f, -0.04f, -0.46f), new Vector3f(0.36f, 0.11f, 0.92f), false, false);
        // Lomo elevado central y patrón de camuflaje
        agregarPieza(world, base, camuflajeMedio,
                new Vector3f(-0.14f, 0.05f, -0.26f), new Vector3f(0.28f, 0.06f, 0.52f), false, false);
        agregarPieza(world, base, camuflajeOscuro,
                new Vector3f(-0.11f, 0.09f, -0.10f), new Vector3f(0.22f, 0.04f, 0.24f), false, false);
        // Visor superior y cámara óptica frontal en la nariz
        agregarPieza(world, base, lenteOscura,
                new Vector3f(-0.10f, 0.065f, 0.06f), new Vector3f(0.20f, 0.03f, 0.14f), false, false);
        agregarPieza(world, base, lenteOscura,
                new Vector3f(-0.06f, -0.025f, 0.44f), new Vector3f(0.12f, 0.07f, 0.05f), false, false);

        // 4 rotores: delantero-izq, delantero-der, trasero-izq, trasero-der
        float[][] motores = {
                {-0.46f, 0.36f},
                {0.46f, 0.36f},
                {-0.46f, -0.36f},
                {0.46f, -0.36f}
        };

        for (float[] m : motores) {
            float mx = m[0];
            float mz = m[1];

            // Brazo desde el fuselaje hacia el motor
            float dirX = mx > 0 ? 1f : -1f;
            float dirZ = mz > 0 ? 1f : -1f;
            agregarPieza(world, base, negroMate,
                    new Vector3f(mx * 0.5f - 0.05f, -0.01f, mz * 0.5f - 0.05f),
                    new Vector3f(Math.abs(mx) * 0.65f + 0.08f, 0.06f, Math.abs(mz) * 0.65f + 0.08f), false, false);

            // Pod/motor central del rotor + pata inferior de apoyo
            agregarPieza(world, base, negroMate,
                    new Vector3f(mx - 0.08f, -0.03f, mz - 0.08f),
                    new Vector3f(0.16f, 0.12f, 0.16f), false, false);
            agregarPieza(world, base, aroNegro,
                    new Vector3f(mx - 0.03f, -0.15f, mz - 0.03f),
                    new Vector3f(0.06f, 0.12f, 0.06f), false, false);

            // Aro protector perimetral en 4 segmentos formando un anillo cuadrado/octogonal
            float radio = 0.27f;
            float grosorAro = 0.045f;
            float altoAro = 0.055f;

            // Lado frontal (+Z) y trasero (-Z) del aro
            agregarPieza(world, base, aroNegro,
                    new Vector3f(mx - radio, -0.02f, mz + radio - grosorAro * 0.5f),
                    new Vector3f(radio * 2f, altoAro, grosorAro), false, false);
            agregarPieza(world, base, aroNegro,
                    new Vector3f(mx - radio, -0.02f, mz - radio - grosorAro * 0.5f),
                    new Vector3f(radio * 2f, altoAro, grosorAro), false, false);

            // Lado derecho (+X) y izquierdo (-X) del aro
            agregarPieza(world, base, aroNegro,
                    new Vector3f(mx + radio - grosorAro * 0.5f, -0.02f, mz - radio),
                    new Vector3f(grosorAro, altoAro, radio * 2f), false, false);
            agregarPieza(world, base, aroNegro,
                    new Vector3f(mx - radio - grosorAro * 0.5f, -0.02f, mz - radio),
                    new Vector3f(grosorAro, altoAro, radio * 2f), false, false);

            // Hélice de 2 aspas girando centrada en (mx, 0.09, mz)
            agregarPieza(world, base, aspa,
                    new Vector3f(mx, 0.09f, mz),
                    new Vector3f(0.40f, 0.018f, 0.055f), true, false);
            agregarPieza(world, base, aspa,
                    new Vector3f(mx, 0.09f, mz),
                    new Vector3f(0.055f, 0.018f, 0.40f), true, true);
        }
    }

    private void agregarPieza(ServerWorld world, Vec3d pos, BlockState state,
                              Vector3f offsetLocal, Vector3f escalaLocal,
                              boolean esRotor, boolean esAspaCruzada) {
        DisplayEntity.BlockDisplayEntity display = EntityType.BLOCK_DISPLAY.create(world);
        if (display == null) return;

        display.refreshPositionAndAngles(pos.x, pos.y, pos.z, 0f, 0f);
        display.setBlockState(state);
        display.setInterpolationDuration(2);

        piezas.add(new PiezaDron(display.getUuid(), offsetLocal, escalaLocal, esRotor, esAspaCruzada));
        world.spawnEntity(display);
    }

    private void actualizarTransformacionDron(ServerWorld world, HostileEntity objetivo) {
        float yaw;
        if (objetivo != null) {
            double dx = objetivo.getX() - posDron.x;
            double dz = objetivo.getZ() - posDron.z;
            yaw = (float) Math.atan2(dx, dz);
        } else {
            yaw = tickContador * 0.08f;
        }

        Quaternionf rotDron = new Quaternionf().rotationY(yaw);
        float giroRotor = tickContador * 0.9f;

        for (PiezaDron pieza : piezas) {
            var ent = world.getEntity(pieza.uuid);
            if (ent instanceof DisplayEntity.BlockDisplayEntity display) {
                display.refreshPositionAndAngles(posDron.x, posDron.y, posDron.z, 0f, 0f);
                display.setInterpolationDuration(2);

                if (pieza.esRotor) {
                    // Centrar alrededor de (pieza.offsetLocal.x, pieza.offsetLocal.y, pieza.offsetLocal.z) y rotar en Y
                    float cx = pieza.offsetLocal.x;
                    float cy = pieza.offsetLocal.y;
                    float cz = pieza.offsetLocal.z;

                    Quaternionf rotAspa = new Quaternionf().rotationY(giroRotor);
                    Vector3f offsetRotado = new Vector3f(pieza.esAspaCruzada ? -pieza.escalaLocal.z * 0.5f : -pieza.escalaLocal.x * 0.5f,
                            0f,
                            pieza.esAspaCruzada ? -pieza.escalaLocal.x * 0.5f : -pieza.escalaLocal.z * 0.5f);
                    offsetRotado.rotate(rotAspa);

                    Vector3f posFinalLocal = new Vector3f(cx, cy, cz).add(offsetRotado);
                    posFinalLocal.rotate(rotDron);

                    Quaternionf rotTotal = new Quaternionf(rotDron).mul(rotAspa);
                    display.setTransformation(new AffineTransformation(
                            posFinalLocal,
                            rotTotal,
                            pieza.escalaLocal,
                            new Quaternionf()
                    ));
                } else {
                    Vector3f posRotada = new Vector3f(pieza.offsetLocal);
                    posRotada.rotate(rotDron);

                    display.setTransformation(new AffineTransformation(
                            posRotada,
                            rotDron,
                            pieza.escalaLocal,
                            new Quaternionf()
                    ));
                }
            }
        }
    }

    private void limpiarPiezas(ServerWorld world) {
        for (PiezaDron pieza : piezas) {
            var ent = world.getEntity(pieza.uuid);
            if (ent != null) {
                ent.discard();
            }
        }
    }

    private void enviarRadio(ServerPlayerEntity player, String mensaje) {
        player.sendMessage(Text.literal(mensaje), false);
        player.sendMessage(Text.literal(mensaje), true);
    }
}