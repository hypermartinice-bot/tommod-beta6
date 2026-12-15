package de.tommod;

/** Die Spielerfigur aus Quadern: Maße in Pixeln, y nach oben, z nach vorne, +x = linke Seite. */
final class PopGeometry {
    enum Part {
        HEAD, BODY, RIGHT_ARM, LEFT_ARM, RIGHT_LEG, LEFT_LEG
    }

    /** Drehpunkt, Quader relativ dazu, Lage auf dem Skin (innen und äußere Schicht). */
    record Box(float px, float py, float pz, float x0, float y0, float z0, float w, float h, float d,
               int u, int v, int outerU, int outerV) {
    }

    /** Eine Fläche: vier Ecken (gegen den Uhrzeigersinn von außen), UV in Skin-Pixeln, Normale. */
    record Face(float[][] corners, float[][] uv, float[] normal) {
    }

    private PopGeometry() {
    }

    static Box box(Part part, boolean slim) {
        float arm = slim ? 3 : 4;
        return switch (part) {
            case HEAD -> new Box(0, 24, 0, -4, 0, -4, 8, 8, 8, 0, 0, 32, 0);
            case BODY -> new Box(0, 24, 0, -4, -12, -2, 8, 12, 4, 16, 16, 16, 32);
            case RIGHT_ARM -> new Box(-5, 22, 0, slim ? -2 : -3, -10, -2, arm, 12, 4, 40, 16, 40, 32);
            case LEFT_ARM -> new Box(5, 22, 0, -1, -10, -2, arm, 12, 4, 32, 48, 48, 48);
            case RIGHT_LEG -> new Box(-1.9f, 12, 0, -2, -12, -2, 4, 12, 4, 0, 16, 0, 32);
            case LEFT_LEG -> new Box(1.9f, 12, 0, -2, -12, -2, 4, 12, 4, 16, 48, 0, 48);
        };
    }

    /** @param inflate Vergrößerung für die äußere Skin-Schicht */
    static Face[] faces(Box b, float inflate, int u, int v) {
        float x0 = b.x0() - inflate;
        float x1 = b.x0() + b.w() + inflate;
        float y0 = b.y0() - inflate;
        float y1 = b.y0() + b.h() + inflate;
        float z0 = b.z0() - inflate;
        float z1 = b.z0() + b.d() + inflate;
        float w = b.w();
        float h = b.h();
        float d = b.d();
        float top = v + d;
        float bottom = v + d + h;
        return new Face[] {
                // vorne
                face(new float[][] {{x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}, {x0, y1, z1}},
                        u + d, bottom, u + d + w, top, 0, 0, 1),
                // hinten
                face(new float[][] {{x1, y0, z0}, {x0, y0, z0}, {x0, y1, z0}, {x1, y1, z0}},
                        u + 2 * d + w, bottom, u + 2 * d + 2 * w, top, 0, 0, -1),
                // rechte Seite
                face(new float[][] {{x0, y0, z0}, {x0, y0, z1}, {x0, y1, z1}, {x0, y1, z0}},
                        u, bottom, u + d, top, -1, 0, 0),
                // linke Seite
                face(new float[][] {{x1, y0, z1}, {x1, y0, z0}, {x1, y1, z0}, {x1, y1, z1}},
                        u + d + w, bottom, u + 2 * d + w, top, 1, 0, 0),
                // oben
                face(new float[][] {{x0, y1, z1}, {x1, y1, z1}, {x1, y1, z0}, {x0, y1, z0}},
                        u + d, v + d, u + d + w, v, 0, 1, 0),
                // unten
                face(new float[][] {{x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}, {x0, y0, z1}},
                        u + d + w, v, u + d + 2 * w, v + d, 0, -1, 0)
        };
    }

    private static Face face(float[][] corners, float uLeft, float vLow, float uRight, float vHigh,
                             float nx, float ny, float nz) {
        float[][] uv = {{uLeft, vLow}, {uRight, vLow}, {uRight, vHigh}, {uLeft, vHigh}};
        return new Face(corners, uv, new float[] {nx, ny, nz});
    }

    /** Durchsichtigkeit 0..1, wie bei Totem Pop Chams. Alles in Ticks bzw. Blöcken. */
    static float alpha(double age, int lifeTime, boolean fadeOut, double displacement, double maxDistance,
                       boolean disperse) {
        if (!fadeOut) {
            return 1f;
        }
        double start = lifeTime * 0.8;
        double life = age >= start ? 1 - (age - start) / Math.max(0.001, lifeTime - start) : 1;
        double spread = disperse && maxDistance > 0 ? 1 - displacement / maxDistance : 1;
        return (float) Math.max(0, Math.min(1, life * spread));
    }

    static float displacement(double age, double speed, double maxDistance) {
        double clamped = Math.max(1, Math.min(10, speed));
        return (float) Math.min(age * Math.pow(clamped / 10, 2) * 2, maxDistance);
    }
}
