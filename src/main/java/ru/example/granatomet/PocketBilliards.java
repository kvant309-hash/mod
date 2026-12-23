package ru.example.granatomet;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public final class PocketBilliards {
    private static final double LEFT_RAIL = 31.0D;
    private static final double RIGHT_RAIL = 353.0D;
    private static final double TOP_RAIL = 151.0D;
    private static final double BOTTOM_RAIL = 197.0D;
    private static final double BALL_RADIUS = 4.2D;
    private static final double POCKET_RADIUS_SQUARED = 9.0D * 9.0D;
    private static final int PHYSICS_SUBSTEPS = 4;
    private static final double[][] POCKETS = {
            {27.0D, 151.0D}, {192.0D, 151.0D}, {357.0D, 151.0D},
            {27.0D, 197.0D}, {192.0D, 197.0D}, {357.0D, 197.0D}
    };

    private PocketBilliards() {
    }

    public static List<Ball> createRack() {
        List<Ball> balls = new ArrayList<>(16);
        balls.add(new Ball(true, 90.0D, 175.0D, 0xFFF4F0E4, 0));
        int[] colors = {
                0xFFEACD32, 0xFF315ED1, 0xFFD23A35, 0xFF6D329E, 0xFFE77C28,
                0xFF269B63, 0xFF9B2434, 0xFF17171D, 0xFFEACD32, 0xFF315ED1,
                0xFFD23A35, 0xFF6D329E, 0xFFE77C28, 0xFF269B63, 0xFF9B2434
        };
        int number = 1;
        for (int row = 0; row < 5; row++) {
            for (int column = 0; column <= row; column++) {
                double y = 175.0D + (column - row / 2.0D) * 8.3D;
                double x = 253.0D + row * 8.5D;
                balls.add(new Ball(false, x, y, colors[number - 1], number));
                number++;
            }
        }
        return balls;
    }

    public static Ball cueBall(List<Ball> balls) {
        return balls.isEmpty() ? null : balls.get(0);
    }

    public static boolean isMoving(List<Ball> balls) {
        for (Ball ball : balls) {
            if (!ball.potted && (Math.abs(ball.vx) > 0.035D || Math.abs(ball.vy) > 0.035D)) {
                return true;
            }
        }
        return false;
    }

    public static int remainingObjectBalls(List<Ball> balls) {
        int remaining = 0;
        for (Ball ball : balls) {
            if (!ball.cue && !ball.potted) {
                remaining++;
            }
        }
        return remaining;
    }

    public static void tick(List<Ball> balls, Consumer<Ball> pottedCallback) {
        for (int step = 0; step < PHYSICS_SUBSTEPS; step++) {
            for (Ball ball : balls) {
                if (!ball.potted) {
                    ball.x += ball.vx / PHYSICS_SUBSTEPS;
                    ball.y += ball.vy / PHYSICS_SUBSTEPS;
                }
            }

            for (int first = 0; first < balls.size(); first++) {
                Ball a = balls.get(first);
                if (a.potted) {
                    continue;
                }
                for (int second = first + 1; second < balls.size(); second++) {
                    Ball b = balls.get(second);
                    if (!b.potted) {
                        collide(a, b);
                    }
                }
            }

            for (Ball ball : balls) {
                if (ball.potted) {
                    continue;
                }
                if (insidePocket(ball.x, ball.y)) {
                    if (ball.cue) {
                        ball.x = 90.0D;
                        ball.y = 175.0D;
                        ball.vx = 0.0D;
                        ball.vy = 0.0D;
                    } else {
                        ball.potted = true;
                        ball.vx = 0.0D;
                        ball.vy = 0.0D;
                        pottedCallback.accept(ball);
                    }
                    continue;
                }

                if (ball.x < LEFT_RAIL + BALL_RADIUS) {
                    ball.x = LEFT_RAIL + BALL_RADIUS;
                    ball.vx = Math.abs(ball.vx) * 0.88D;
                } else if (ball.x > RIGHT_RAIL - BALL_RADIUS) {
                    ball.x = RIGHT_RAIL - BALL_RADIUS;
                    ball.vx = -Math.abs(ball.vx) * 0.88D;
                }
                if (ball.y < TOP_RAIL + BALL_RADIUS) {
                    ball.y = TOP_RAIL + BALL_RADIUS;
                    ball.vy = Math.abs(ball.vy) * 0.88D;
                } else if (ball.y > BOTTOM_RAIL - BALL_RADIUS) {
                    ball.y = BOTTOM_RAIL - BALL_RADIUS;
                    ball.vy = -Math.abs(ball.vy) * 0.88D;
                }

                double friction = Math.pow(0.986D, 1.0D / PHYSICS_SUBSTEPS);
                ball.vx *= friction;
                ball.vy *= friction;
                if (Math.abs(ball.vx) < 0.025D) {
                    ball.vx = 0.0D;
                }
                if (Math.abs(ball.vy) < 0.025D) {
                    ball.vy = 0.0D;
                }
            }
        }
    }

    private static boolean insidePocket(double x, double y) {
        for (double[] pocket : POCKETS) {
            double dx = x - pocket[0];
            double dy = y - pocket[1];
            if (dx * dx + dy * dy <= POCKET_RADIUS_SQUARED) {
                return true;
            }
        }
        return false;
    }

    private static void collide(Ball a, Ball b) {
        double dx = b.x - a.x;
        double dy = b.y - a.y;
        double distanceSquared = dx * dx + dy * dy;
        double diameter = BALL_RADIUS * 2.0D;
        if (distanceSquared <= 0.0001D || distanceSquared >= diameter * diameter) {
            return;
        }

        double distance = Math.sqrt(distanceSquared);
        double nx = dx / distance;
        double ny = dy / distance;
        double overlap = (diameter - distance) * 0.5D;
        a.x -= nx * overlap;
        a.y -= ny * overlap;
        b.x += nx * overlap;
        b.y += ny * overlap;

        double relativeVelocity = (b.vx - a.vx) * nx + (b.vy - a.vy) * ny;
        if (relativeVelocity < 0.0D) {
            double impulse = -(1.0D + 0.94D) * relativeVelocity * 0.5D;
            a.vx -= impulse * nx;
            a.vy -= impulse * ny;
            b.vx += impulse * nx;
            b.vy += impulse * ny;
        }
    }

    public static final class Ball {
        private final boolean cue;
        private final int color;
        private final int number;
        private double x;
        private double y;
        private double vx;
        private double vy;
        private boolean potted;

        private Ball(boolean cue, double x, double y, int color, int number) {
            this.cue = cue;
            this.x = x;
            this.y = y;
            this.color = color;
            this.number = number;
        }

        public boolean isCue() { return cue; }
        public boolean isPotted() { return potted; }
        public double getX() { return x; }
        public double getY() { return y; }
        public int getColor() { return color; }
        public int getNumber() { return number; }
        public void setVelocity(double vx, double vy) { this.vx = vx; this.vy = vy; }
    }
}
