package ru.svocraft.aerosani;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;

/** Local motor and loose surface sounds. SBW handles the horn, road skids, impacts and fire. */
final class AtvAudio {
    private static final SoundSource CATEGORY = SoundSource.AMBIENT;
    private static final SoundEvent IDLE = sound("atv.idle");
    private static final SoundEvent LOAD = sound("atv.load");
    private Loop idle, load;
    private boolean wasSliding;

    private static SoundEvent sound(String path) {
        return SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("aerosani", path));
    }

    private static boolean audible(Atv atv) {
        var client = Minecraft.getInstance();
        return client.level == atv.level() && client.player != null && !atv.isRemoved() && !atv.isSilent()
            && client.options.getSoundSourceVolume(SoundSource.MASTER) > 0
            && client.options.getSoundSourceVolume(CATEGORY) > 0
            && client.gameRenderer.getMainCamera().getPosition().distanceToSqr(atv.position()) < 48 * 48;
    }

    void tick(Atv atv) {
        if (!audible(atv)) return;
        boolean sliding = atv.slidingTyres();
        if (sliding && !wasSliding) {
            var pos = atv.tyreContact();
            var state = atv.level().getBlockState(pos);
            if (state.is(BlockTags.MINEABLE_WITH_SHOVEL)) {
                var sound = state.getSoundType(atv.level(), pos, atv);
                atv.level().playLocalSound(atv.getX(), atv.getY(), atv.getZ(),
                    sound.getFallSound(), CATEGORY, 0.36f, 0.78f, false);
            }
        }
        wasSliding = sliding;
        idle = ensurePlaying(atv, idle, IDLE, AtvMotor.Band.IDLE);
        load = ensurePlaying(atv, load, LOAD, AtvMotor.Band.LOAD);
    }

    private static Loop ensurePlaying(Atv atv, Loop loop, SoundEvent sound, AtvMotor.Band band) {
        if (band.gain(atv.rpm(1)) <= 0) return loop;
        var sounds = Minecraft.getInstance().getSoundManager();
        // Resource reload or an audio-device switch can drop a channel without stopping its instance.
        if (loop == null || loop.isStopped() || (atv.tickCount % 10 == 0 && !sounds.isActive(loop))) {
            loop = new Loop(atv, sound, band);
            sounds.play(loop);
        }
        return loop;
    }

    private static final class Loop extends AbstractTickableSoundInstance {
        private final Atv atv;
        private final AtvMotor.Band band;
        private int quietTicks;

        Loop(Atv atv, SoundEvent sound, AtvMotor.Band band) {
            super(sound, CATEGORY, SoundInstance.createUnseededRandom());
            this.atv = atv;
            this.band = band;
            looping = true;
            volume = 0;
            tick(); // Position the sound before the first OpenAL frame.
        }

        @Override public void tick() {
            if (!audible(atv)) {
                stop();
                return;
            }
            x = atv.getX();
            y = atv.getY() + 0.52;
            z = atv.getZ();
            float rpm = atv.rpm(1);
            float target = atv.getEngineSoundVolume() * band.gain(rpm);
            if (target > 0) {
                pitch = band.pitch(rpm);
                quietTicks = 0;
            }
            volume += Math.clamp(target - volume, -0.12f, 0.1f);
            if (volume <= 0 && (++quietTicks >= 6 || !atv.powered())) stop();
        }
    }
}
