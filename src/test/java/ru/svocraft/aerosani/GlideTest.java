package ru.svocraft.aerosani;

public final class GlideTest {
    private static void close(double actual, double expected) {
        if (Math.abs(actual - expected) > 1e-8) throw new AssertionError(actual + " != " + expected);
    }
    @org.junit.Test public void surfaceLimitsBrakingAndReverse() {
        for (int cold = 0; cold <= 4; cold++) {
            double v = 0;
            for (int i = 0; i < 100; i++) v = Glide.advance(v,cold,1,false,false);
            close(v * 72, 50 + 6.25 * cold);
            for (int i = 0; i < 25; i++) v = Glide.advance(v,cold,1,true,false);
            close(v,0);
            for (int i = 0; i < 40; i++) v = Glide.advance(v,cold,-1,false,false);
            close(v,-.21);
            for (int i = 0; i < 40; i++) v = Glide.advance(v,cold,1,false,true);
            close(v,0);
        }
    }

    @org.junit.Test public void leavingSnowSlowsGradually() {
        double v = 75.0/72;
        for (int i = 0; i < 30; i++) {
            double next = Glide.advance(v,0,1,false,false);
            if (next > v || v-next > .014001) throw new AssertionError("Discontinuous braking");
            v = next;
        }
        close(v,50.0/72);
    }
}
