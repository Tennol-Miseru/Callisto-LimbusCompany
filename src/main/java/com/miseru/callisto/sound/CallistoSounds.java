package com.miseru.callisto.sound;

import com.miseru.callisto.MiseruMod;
import com.miseru.callisto.entity.CallistoEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Central sound registry and gameplay routing for Callisto.
 *
 * Weapon / skill effects are shared by player and NPC Tibia users.
 * All supplied character voice recordings belong to Callisto and are NPC-only.
 */
public final class CallistoSounds {
    private static final Random RANDOM = new Random();
    private static final Map<UUID, Long> LAST_COMBO_VOICE = new ConcurrentHashMap<>();
    private static final Map<UUID, long[]> LAST_COMBO_EFFORT = new ConcurrentHashMap<>();
    private static final long NPC_COMBO_EFFORT_COOLDOWN_TICKS = 80L;

    public static final SoundEvent SPOTLIGHT = register("spotlight");
    public static final SoundEvent VOICE_HAT_STARTLED = register("voice_hat_startled");
    public static final SoundEvent VOICE_9SV_BAT15_01 = register("voice_9sv_bat15_01");

    public static final SoundEvent VOICE_HUMAN_THEATRE_1 = register("voice_human_theatre_1");
    public static final SoundEvent VOICE_HUMAN_THEATRE_2 = register("voice_human_theatre_2");
    public static final SoundEvent VOICE_RED_THREAD = register("voice_red_thread");

    public static final SoundEvent VOICE_EFFORT_1 = register("voice_effort_1");
    public static final SoundEvent VOICE_EFFORT_2 = register("voice_effort_2");
    public static final SoundEvent VOICE_EFFORT_3 = register("voice_effort_3");
    public static final SoundEvent VOICE_EFFORT_4 = register("voice_effort_4");
    public static final SoundEvent VOICE_EFFORT_5 = register("voice_effort_5");
    public static final SoundEvent VOICE_EFFORT_6 = register("voice_effort_6");
    public static final SoundEvent VOICE_ATTACK_GRUNT = register("voice_attack_grunt");
    public static final SoundEvent VOICE_ATTACK_EFFORT_2 = register("voice_attack_effort_2");

    public static final SoundEvent VOICE_COMBO_ULTIMATE_A = register("voice_combo_ultimate_a");
    public static final SoundEvent VOICE_COMBO_ULTIMATE_B = register("voice_combo_ultimate_b");
    public static final SoundEvent VOICE_COMBO_ULTIMATE_C = register("voice_combo_ultimate_c");

    public static final SoundEvent VOICE_SUMMON_WAVE_1 = register("voice_summon_wave_1");
    public static final SoundEvent VOICE_SUMMON_WAVE_2 = register("voice_summon_wave_2");
    public static final SoundEvent VOICE_SUMMON_WAVE_3 = register("voice_summon_wave_3");

    public static final SoundEvent WEAPON_SLASH_1 = register("weapon_slash_1");
    public static final SoundEvent WEAPON_SLASH_2 = register("weapon_slash_2");
    public static final SoundEvent WEAPON_SLASH_3 = register("weapon_slash_3");
    public static final SoundEvent WEAPON_HEAVY_SLASH = register("weapon_heavy_slash");
    public static final SoundEvent WEAPON_EXPAND = register("weapon_expand");
    public static final SoundEvent WEAPON_EXPAND_STRONG = register("weapon_expand_strong");
    public static final SoundEvent WEAPON_SLAM_1 = register("weapon_slam_1");
    public static final SoundEvent WEAPON_SLAM_2 = register("weapon_slam_2");
    public static final SoundEvent WEAPON_BONE_SPIKE_RED_THREAD = register("weapon_bone_spike_red_thread");
    public static final SoundEvent WEAPON_BONE_SPIKE_HUMAN_THEATRE = register("weapon_bone_spike_human_theatre");

    private CallistoSounds() { }

    private static SoundEvent register(String path) {
        Identifier id = Identifier.of(MiseruMod.MOD_ID, path);
        return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
    }

    /** Forces this class to initialize all custom sound events during mod startup. */
    public static void register() { }

    /** Clears per-entity voice cooldowns when the integrated/dedicated server stops. */
    public static void clearCooldowns() {
        LAST_COMBO_VOICE.clear();
        LAST_COMBO_EFFORT.clear();
    }

    private static SoundCategory category(LivingEntity actor) {
        return actor instanceof CallistoEntity ? SoundCategory.HOSTILE : SoundCategory.PLAYERS;
    }

    private static void play(LivingEntity actor, SoundEvent sound, float volume) {
        if (actor == null || sound == null || !(actor.getWorld() instanceof ServerWorld world)) return;
        // Entity-attached playback keeps long NPC voice lines following Callisto as it moves.
        world.playSoundFromEntity(null, actor, sound, category(actor), volume, 1.0F);
    }

    private static void playAt(LivingEntity actor, BlockPos pos, SoundEvent sound, float volume) {
        if (actor == null || sound == null || !(actor.getWorld() instanceof ServerWorld world)) return;
        world.playSound(null, pos, sound, category(actor), volume, 1.0F);
    }

    /** Voice recordings from the parent audio folder are reserved for Callisto NPCs. */
    private static void playNpcVoice(LivingEntity actor, SoundEvent voice, float volume) {
        if (!(actor instanceof CallistoEntity)) return;
        play(actor, voice, volume);
    }

    private static SoundEvent random(SoundEvent... choices) {
        return choices[RANDOM.nextInt(choices.length)];
    }

    /** Six-step weapon impacts; the weapon layer is shared by players and Callisto NPCs. */
    public static void playComboAttack(LivingEntity actor, int step) {
        SoundEvent weapon = switch (step) {
            case 1 -> WEAPON_SLASH_1;
            case 2 -> WEAPON_SLASH_2;
            case 3 -> WEAPON_SLASH_3;
            case 4 -> WEAPON_HEAVY_SLASH;
            case 5 -> random(WEAPON_EXPAND, WEAPON_EXPAND_STRONG);
            case 6 -> WEAPON_SLASH_3;
            default -> WEAPON_SLASH_1;
        };
        play(actor, weapon, step >= 4 ? 0.95F : 0.82F);

        // The six short exertion takes are character vocals, not weapon sounds.
        if (actor instanceof CallistoEntity callisto && step >= 1 && step <= 6
                && callisto.getWorld() instanceof ServerWorld world) {
            SoundEvent effort = switch (step) {
                case 1 -> VOICE_EFFORT_1;
                case 2 -> VOICE_EFFORT_2;
                case 3 -> VOICE_EFFORT_3;
                case 4 -> VOICE_EFFORT_4;
                case 5 -> VOICE_EFFORT_5;
                case 6 -> VOICE_EFFORT_6;
                default -> null;
            };
            long[] lastByStep = LAST_COMBO_EFFORT.computeIfAbsent(callisto.getUuid(), ignored -> {
                long[] initial = new long[7];
                java.util.Arrays.fill(initial, -1L);
                return initial;
            });
            long now = world.getTime();
            // Each step has its own cooldown: normal six-hit voice variety is kept,
            // but a rapidly restarted combo cannot repeat the same exertion line.
            if (lastByStep[step] < 0L || now - lastByStep[step] >= NPC_COMBO_EFFORT_COOLDOWN_TICKS) {
                lastByStep[step] = now;
                playNpcVoice(actor, effort, 0.78F);
            }
        }
    }

    /** One long named-combo voice line per NPC combo start; avoids overlapping lines. */
    public static void playNpcComboVoice(LivingEntity actor) {
        if (!(actor instanceof CallistoEntity) || !(actor.getWorld() instanceof ServerWorld world)) return;
        long now = world.getTime();
        Long last = LAST_COMBO_VOICE.get(actor.getUuid());
        if (last != null && now - last < 180L) return;
        LAST_COMBO_VOICE.put(actor.getUuid(), now);
        playNpcVoice(actor, random(VOICE_COMBO_ULTIMATE_A, VOICE_COMBO_ULTIMATE_B, VOICE_COMBO_ULTIMATE_C), 0.95F);
    }

    /** Short NPC effort vocals used for the jump-slam skill. */
    public static void playNpcSkillGrunt(LivingEntity actor) {
        if (!(actor instanceof CallistoEntity)) return;
        playNpcVoice(actor, random(VOICE_ATTACK_GRUNT, VOICE_ATTACK_EFFORT_2), 0.82F);
    }

    /** Red Thread character voice; NPC-only. Players receive the skill effect sounds without this line. */
    public static void playRedThreadVoice(LivingEntity actor) {
        playNpcVoice(actor, VOICE_RED_THREAD, 1.0F);
    }

    /** Two randomized Human Theatre character voice takes; NPC-only. */
    public static void playHumanTheatreVoice(LivingEntity actor) {
        playNpcVoice(actor, random(VOICE_HUMAN_THEATRE_1, VOICE_HUMAN_THEATRE_2), 1.0F);
    }

    /** Bone-spike emergence sound at the Human Theatre impalement point. */
    public static void playHumanTheatreSpike(LivingEntity actor, BlockPos pos) {
        playAt(actor, pos, WEAPON_BONE_SPIKE_HUMAN_THEATRE, 1.0F);
    }

    /** Bone-spike field emergence sound for the Red Thread burst. */
    public static void playRedThreadSpike(LivingEntity actor, BlockPos pos) {
        playAt(actor, pos, WEAPON_BONE_SPIKE_RED_THREAD, 1.0F);
    }

    /** Two impact takes for the Tibia jump slam. */
    public static void playJumpSlamImpact(LivingEntity actor) {
        play(actor, random(WEAPON_SLAM_1, WEAPON_SLAM_2), 1.0F);
    }

    /** Three supplied summon lines map to the first three health-threshold waves. */
    public static void playSummonVoice(CallistoEntity actor, int wave, int successfulSummons) {
        if (successfulSummons <= 0) return;
        SoundEvent voice = switch (wave) {
            case 1 -> VOICE_SUMMON_WAVE_1;
            case 2 -> VOICE_SUMMON_WAVE_2;
            case 3 -> VOICE_SUMMON_WAVE_3;
            default -> null; // No fourth-wave line was present in the supplied audio pack.
        };
        playNpcVoice(actor, voice, 1.0F);
    }
}
