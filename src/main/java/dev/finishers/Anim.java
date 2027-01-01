package dev.finishers;

/**
 * Keyframe animations. Each row is:
 * tick,
 * lean (degrees, + forward), spin (degrees), lift (pixels), step (pixels forward), side (pixels),
 * pivot (24 = rotate around feet, 12 = around waist, for flips),
 * headX, rightArmX, rightArmZ, leftArmX, leftArmZ, rightLegX, leftLegX (radians; negative X swings forward),
 * ease into this key (0 smooth, 1 snap, 2 linear, 3 overshoot)
 */
final class Anim {
    static final int CHANNELS = 13;
    static final int BLADE = 0, BEHEAD = 1, IMPALE = 2, TORNADO = 3, SMASH = 4, ARCHER = 5, BEG = 6, AIR = 7, CIRCLE = 8, SWING = 9, STORM = 10, BLINK = 11;
    static final int TAUNT = 44; // ticks the attacker celebrates afterwards
    private static final int CIRCLE_TIME = 64;
    static final String[] NAMES = {"blade", "behead", "impale", "tornado", "smash", "archer", "beg", "air", "circle", "swing", "storm", "blink"};
    private static final int HITSTOP = 3;

    /** Ticks where both bodies freeze for a moment. */
    private static final int[][] IMPACTS = {
        {10, 22, 40, 70}, {18}, {12, 46}, {10, 19, 28, 50}, {36}, {10, 38, 54}, {12, 104}, {10, 30, 48}, {72, 90, 108}, {14, 64}, {46}, {12, 20, 28, 36, 54}
    };

    private static final float[][][] ATTACKER = {
        { // blade: dash cut, spin cut, flip over, plunge
            {0,  0,0,0,0,0,24,        0, 0,0, 0,0, 0,0, 0},
            {6,  -8,-60,-2,-5,0,24,   0, -2.9f,.6f, -.6f,-.3f, -.5f,.6f, 0},
            {10, 22,40,0,9,0,24,      0, -.4f,-.5f, .8f,-.6f, -.9f,.7f, 1},
            {15, 12,60,0,9,0,24,      0, -.3f,-.6f, .8f,-.5f, -.8f,.6f, 0},
            {22, 8,405,4,10,4,24,     0, -1.6f,1.4f, -1.2f,-1.2f, -.4f,.2f, 2},
            {28, 0,360,0,10,0,24,     0, -.6f,.5f, -.4f,-.2f, -.3f,.3f, 0},
            {32, 15,360,-4,8,0,24,    0, .6f,.4f, .6f,-.4f, -1.0f,.8f, 0},
            {40, 360,360,30,18,0,12,  0, -3.0f,.2f, -3.0f,-.2f, -1.4f,-1.2f, 2},
            {48, 360,360,0,34,0,12,   0, -.5f,.3f, -.5f,-.3f, -.9f,.9f, 1},
            {56, 340,540,0,30,8,12,   0, -1.5f,1.3f, -.5f,-1.0f, -.4f,.4f, 0},
            {64, 350,720,0,28,0,12,   .5f, -3.1f,.1f, -1.0f,0, -1.5f,.9f, 0},
            {70, 398,720,-7,28,0,24,  .7f, -.6f,0, -1.0f,0, -1.5f,.9f, 1},
            {82, 390,720,-7,28,0,24,  .6f, -.6f,0, -1.0f,0, -1.5f,.9f, 0},
            {94, 360,720,0,24,0,24,   .2f, -.2f,.3f, 0,0, 0,0, 0}},
        { // behead: circle them, double spin, cut, flourish
            {0,  0,0,0,0,0,24,        0, 0,0, 0,0, 0,0, 0},
            {5,  10,-40,0,6,10,24,    0, -.5f,.8f, .5f,-.3f, -.9f,.7f, 0},
            {10, 10,-90,-3,14,14,24,  0, -1.4f,1.5f, .6f,-.5f, .7f,-.9f, 0},
            {13, 8,-130,-4,6,8,24,    0, -1.5f,1.6f, -.8f,0, -.8f,.6f, 0},
            {18, 14,435,0,8,0,24,     0, -1.6f,-.2f, .8f,-1.0f, -.9f,.7f, 1},
            {24, 14,720,-2,10,-4,24,  0, -1.3f,1.5f, -.6f,-1.3f, -.6f,.5f, 3},
            {38, 8,720,-2,10,-4,24,   0, -1.0f,1.2f, -.4f,-.8f, -.6f,.5f, 0},
            {46, 0,900,0,10,0,24,     0, -2.9f,.5f, 0,-.2f, 0,0, 0},
            {54, -4,900,0,10,0,24,    .3f, .5f,.3f, -.3f,-.2f, -.2f,.2f, 3},
            {76, 0,900,0,10,0,24,     .4f, .4f,.3f, 0,0, 0,0, 0}},
        { // impale: charge, run through, hoist, spin them round, slam
            {0,  0,0,0,0,0,24,        0, 0,0, 0,0, 0,0, 0},
            {7,  -10,-45,-2,-10,0,24, 0, .9f,.3f, -1.4f,0, -.7f,.7f, 0},
            {12, 24,25,-2,9,0,24,     0, -1.6f,0, .8f,-.5f, -1.0f,.9f, 1},
            {22, 16,10,-2,9,0,24,     0, -1.6f,0, .4f,-.3f, -.9f,.8f, 0},
            {30, -18,0,0,9,0,24,      -.5f, -2.8f,.1f, -2.7f,-.1f, -.4f,.4f, 3},
            {40, -14,360,0,9,0,24,    -.4f, -2.9f,.1f, -2.8f,-.1f, -.3f,.3f, 2},
            {46, 42,360,-5,14,0,24,   .5f, -.5f,.1f, -.4f,-.1f, -1.1f,.9f, 1},
            {56, 34,360,-5,14,0,24,   .5f, -.5f,.1f, -.3f,-.1f, -1.1f,.9f, 0},
            {64, -10,360,0,6,0,24,    0, .7f,.4f, -.5f,-.3f, -.3f,.3f, 1},
            {80, 0,360,0,6,0,24,      .3f, -.2f,.2f, 0,0, 0,0, 0}},
        { // tornado: punch, backhand, spinning kick, launch and spike
            {0,  0,0,0,0,0,24,        0, 0,0, 0,0, 0,0, 0},
            {6,  -6,-35,0,4,0,24,     0, .8f,.3f, -1.5f,0, -.4f,.4f, 0},
            {10, 18,30,0,9,0,24,      0, -1.6f,0, .6f,-.3f, -.7f,.6f, 1},
            {15, 0,60,0,9,0,24,       0, -.5f,.4f, -1.2f,.2f, -.4f,.4f, 0},
            {19, 16,-40,0,11,0,24,    0, .6f,.6f, -1.7f,0, -.7f,.6f, 1},
            {24, -14,120,2,10,0,24,   0, -.3f,1.3f, -.3f,-1.3f, -.3f,.2f, 0},
            {28, -28,370,6,12,0,24,   0, .3f,1.4f, .3f,-1.4f, -1.8f,.3f, 1},
            {36, 10,360,-5,10,0,24,   0, .7f,.4f, .7f,-.4f, -.9f,.9f, 0},
            {42, -10,360,22,16,0,24,  -.6f, -2.9f,.3f, -.5f,-.5f, -1.2f,.4f, 3},
            {46, -30,540,30,20,0,12,  0, -3.1f,.2f, -3.1f,-.2f, -.8f,-.3f, 2},
            {50, 40,720,18,22,0,12,   .5f, -.4f,.1f, -.4f,-.1f, -.3f,.5f, 1},
            {58, 20,720,-5,22,0,24,   .4f, -.8f,.4f, .3f,-.5f, -1.3f,.9f, 1},
            {80, 0,720,0,18,0,24,     .2f, -.2f,.2f, 0,0, 0,0, 0}},
        { // smash: leap, front flip, crater
            {0,  0,0,0,0,0,24,        0, 0,0, 0,0, 0,0, 0},
            {8,  25,0,-6,-6,0,24,     0, .9f,.3f, .9f,-.3f, -1.2f,1.0f, 0},
            {18, -10,180,40,-2,0,12,  -.3f, -3.0f,.2f, -3.0f,-.2f, -.9f,.3f, 3},
            {30, 360,360,46,10,0,12,  0, -3.1f,.1f, -3.1f,-.1f, -1.5f,-1.3f, 2},
            {33, 350,360,40,14,0,12,  -.3f, -3.3f,.1f, -3.3f,-.1f, -.5f,.3f, 0},
            {36, 405,360,-6,16,0,24,  .6f, -.6f,.1f, -.6f,-.1f, -1.4f,1.0f, 1},
            {50, 398,360,-6,16,0,24,  .5f, -.6f,.1f, -.6f,-.1f, -1.4f,1.0f, 0},
            {62, 360,360,0,10,0,24,   0, -2.6f,.3f, 0,0, -.2f,.2f, 3},
            {76, 360,360,0,10,0,24,   .2f, -2.4f,.4f, 0,0, 0,0, 0}},
        { // archer: kick back, draw, shoot, backflip, final shot
            {0,  0,0,0,0,0,24,        0, 0,0, 0,0, 0,0, 0},
            {6,  -8,-30,0,4,0,24,     0, -.3f,.5f, -.3f,-.5f, .5f,-.2f, 0},
            {10, -22,0,2,9,0,24,      0, .4f,.6f, .4f,-.6f, -1.7f,.2f, 1},
            {18, 0,360,0,-8,0,24,     0, -1.2f,.2f, -1.4f,0, -.3f,.3f, 2},
            {30, -6,360,0,-10,0,24,   0, -1.5f,-.1f, -1.6f,.4f, -.5f,.5f, 0},
            {38, -14,360,0,-14,0,24,  0, -1.7f,-.1f, -1.3f,.4f, -.5f,.5f, 1},
            {46, -200,360,24,-18,0,12,0, -2.6f,.4f, -2.6f,-.4f, -1.4f,-1.2f, 2},
            {50, -360,360,6,-20,0,12, 0, -1.5f,-.1f, -1.6f,.4f, -.8f,.6f, 2},
            {54, -366,360,-6,-20,0,24,.2f, -1.6f,-.1f, -1.4f,.5f, -1.4f,1.0f, 1},
            {66, -360,360,0,-20,0,24, 0, -1.0f,.1f, -.6f,.2f, 0,0, 0},
            {78, -360,360,0,-20,0,24, .2f, -.2f,.1f, 0,0, 0,0, 0}},
        { // beg: kick them down, stalk after them, walk round and execute
            {0,  0,0,0,0,0,24,        0, 0,0, 0,0, 0,0, 0},
            {8,  -6,-30,0,1,0,24,     0, -.4f,.4f, -.4f,-.4f, .5f,-.3f, 0},
            {12, -20,0,1,8,0,24,      0, .5f,.6f, .4f,-.6f, -1.8f,.25f, 1},
            {24, 0,0,0,0,0,24,        0, -.2f,.15f, 0,-.1f, 0,0, 0},
            {36, 0,0,0,0,0,24,        .4f, -.2f,.15f, 0,-.1f, 0,0, 0},
            {44, 3,0,1,6,0,24,        .4f, .2f,.15f, -.3f,-.1f, -.6f,.6f, 0},
            {52, 3,0,0,12,0,24,       .4f, -.4f,.15f, .3f,-.1f, .6f,-.6f, 0},
            {60, 3,0,1,18,0,24,       .4f, .2f,.15f, -.3f,-.1f, -.6f,.6f, 0},
            {68, 3,0,0,26,0,24,       .4f, -.3f,.15f, .2f,-.1f, .3f,-.3f, 0},
            {76, 0,0,0,27,0,24,       .6f, -1.5f,0, 0,-.15f, -.2f,.2f, 0},
            {84, 0,-35,1,32,9,24,     .4f, -.5f,.4f, -.2f,-.2f, -.6f,.6f, 0},
            {92, 0,-68,0,38,14,24,    .4f, -.4f,.3f, -.2f,-.2f, -.3f,.3f, 0},
            {100,-20,-80,1,37,14,24,  .2f, -3.1f,.15f, -2.9f,-.15f, -.5f,.4f, 0},
            {104,34,-60,-4,40,11,24,  .5f, -.5f,-.1f, -.5f,.1f, -1.2f,.9f, 1},
            {118,30,-60,-4,40,11,24,  .5f, -.5f,-.1f, -.5f,.1f, -1.2f,.9f, 0},
            {134,0,60,0,34,20,24,     .3f, -.2f,.2f, 0,-.1f, 0,0, 0},
            {146,0,80,0,30,26,24,     .4f, -.2f,.2f, 0,-.1f, -.4f,.4f, 0}},
        { // air: uppercut, chase into the sky, meteor kick
            {0,  0,0,0,0,0,24,        0, 0,0, 0,0, 0,0, 0},
            {6,  28,-40,-7,2,0,24,    0, .8f,.5f, -.8f,-.3f, -1.3f,.9f, 0},
            {10, -14,30,6,10,0,24,    -.4f, -3.0f,.2f, .6f,-.5f, -.9f,.4f, 1},
            {18, 30,0,-8,10,0,24,     -.8f, .8f,.5f, .8f,-.5f, -1.4f,1.0f, 0},
            {26, -10,360,34,8,0,12,   -.2f, -2.8f,.8f, -.8f,-1.2f, -1.4f,-.5f, 3},
            {30, 24,405,34,12,0,12,   .3f, -.4f,-.5f, .8f,-.8f, -.9f,.6f, 1},
            {38, 360,360,40,12,0,12,  0, -2.8f,.6f, -2.8f,-.6f, -1.5f,-1.3f, 2},
            {44, 340,360,42,10,0,12,  .4f, -.6f,1.4f, -.6f,-1.4f, -2.2f,.4f, 0},
            {48, 395,360,28,18,0,12,  .5f, .6f,1.3f, .6f,-1.3f, -1.1f,.6f, 1},
            {56, 385,360,-7,16,0,24,  .5f, .4f,.9f, -.8f,-.4f, -1.4f,1.0f, 1},
            {66, 385,360,-7,16,0,24,  .4f, .4f,.9f, -.8f,-.4f, -1.4f,1.0f, 0},
            {80, 360,360,0,12,0,24,   .2f, -.2f,.2f, 0,0, 0,0, 0}},
        { // circle: dash past taking an arm, dash back for the other, then the head
            {0,  0,0,0,0,0,24,        0, 0,0, 0,0, 0,0, 0},
            {64, 0,-360,0,0,0,24,     0, -.2f,.2f, 0,-.1f, 0,0, 0},
            {69, 26,-405,-6,-8,0,24,  -.4f, .9f,.4f, -.9f,-.3f, -1.3f,.9f, 0},
            {72, 30,-330,0,32,8,24,   0, -1.6f,1.4f, .7f,-.6f, -1.0f,1.0f, 1},
            {80, 14,-180,-4,34,8,24,  0, -.8f,1.0f, .4f,-.5f, -1.0f,.8f, 0},
            {86, 26,-180,-6,40,6,24,  -.4f, .9f,.4f, -.9f,-.3f, -1.3f,.9f, 0},
            {90, 30,-150,0,0,-9,24,   0, -1.6f,1.4f, .7f,-.6f, -1.0f,1.0f, 1},
            {98, 10,0,-3,-6,-9,24,    0, -.8f,1.0f, .4f,-.5f, -.8f,.7f, 0},
            {104,0,-50,-2,0,0,24,     0, -2.0f,1.5f, -.4f,-.3f, -.6f,.5f, 0},
            {108,8,405,6,9,0,24,      0, -1.7f,-.4f, .8f,-1.0f, -.9f,.7f, 1},
            {118,8,360,-2,9,0,24,     0, -1.0f,-.6f, .3f,-.6f, -.6f,.5f, 0},
            {136,0,360,0,6,0,24,      .4f, -.2f,.2f, 0,0, 0,0, 0}},
        {{0, 0,0,0,0,0,24, 0, 0,0, 0,0, 0,0, 0},
            {96, 0,0,0,0,0,24, 0, 0,0, 0,0, 0,0, 0}},
        {{0, 0,0,0,0,0,24, 0, 0,0, 0,0, 0,0, 0},
            {84, 0,0,0,0,0,24, 0, 0,0, 0,0, 0,0, 0}},
        {{0, 0,0,0,0,0,24, 0, 0,0, 0,0, 0,0, 0},
            {80, 0,0,0,0,0,24, 0, 0,0, 0,0, 0,0, 0}}
    };

    private static final float[][][] VICTIM = {
        {
            {0,  0,0,0,0,0,24,        0, 0,0, 0,0, 0,0, 0},
            {8,  0,0,0,0,0,24,        0, -.9f,.2f, -.9f,-.2f, 0,0, 0},
            {10, -20,45,1,-5,0,24,    -.6f, -1.2f,1.1f, -.6f,-.8f, -.6f,.3f, 1},
            {19, -4,30,0,-5,0,24,     .3f, -.3f,.4f, -.3f,-.3f, 0,0, 0},
            {22, -18,-380,6,-8,0,24,  -.6f, -1.6f,1.5f, -1.6f,-1.5f, -.5f,.5f, 1},
            {32, 14,-360,-3,-8,0,24,  .6f, -.2f,.3f, -.2f,-.3f, .3f,-.2f, 0},
            {40, -40,-360,14,-10,0,24,-.7f, -2.4f,1.2f, -2.4f,-1.2f, -.8f,.2f, 1},
            {48, -90,-360,3,-10,0,24, .3f, -2.6f,1.0f, -2.4f,-1.0f, -.3f,.2f, 1},
            {53, -76,-360,8,-11,0,24, -.2f, -2.4f,1.1f, -2.2f,-1.1f, -.6f,.4f, 0},
            {58, -90,-360,3,-11,0,24, 0, -2.6f,1.1f, -2.3f,-1.0f, -.1f,.2f, 0},
            {70, -90,-360,3,-11,0,24, .5f, -.6f,1.4f, -.5f,-1.4f, -.9f,.7f, 1},
            {94, -90,-360,3,-11,0,24, 0, -2.7f,1.0f, -2.2f,-1.1f, -.1f,.2f, 0}},
        {
            {0,  0,0,0,0,0,24,        0, 0,0, 0,0, 0,0, 0},
            {8,  0,35,0,0,0,24,       0, -.8f,.3f, -.8f,-.3f, 0,0, 0},
            {13, -6,-40,0,-2,0,24,    0, -1.4f,.6f, -1.2f,-.6f, -.3f,.3f, 0},
            {18, -8,0,1,-3,0,24,      0, -1.5f,.8f, -1.5f,-.8f, -.2f,.2f, 0},
            {28, 0,25,0,-3,0,24,      0, -.2f,.4f, -.2f,-.4f, 0,0, 0},
            {40, 8,0,-10,-3,0,24,     0, .2f,.15f, .2f,-.15f, 1.45f,1.35f, 0},
            {52, 14,0,-10,-3,0,24,    0, .1f,.2f, .1f,-.2f, 1.45f,1.35f, 0},
            {60, 90,0,3,-3,0,24,      0, -2.8f,.4f, -.2f,-.5f, .1f,-.1f, 1},
            {76, 90,0,3,-3,0,24,      0, -2.8f,.4f, -.2f,-.5f, .1f,-.1f, 0}},
        {
            {0,  0,0,0,0,0,24,        0, 0,0, 0,0, 0,0, 0},
            {10, 0,0,0,0,0,24,        0, -.3f,.2f, -.3f,-.2f, 0,0, 0},
            {12, 26,0,1,-2,0,24,      .6f, -1.3f,.2f, -1.3f,-.2f, .4f,.2f, 1},
            {22, 18,0,2,-2,0,24,      .6f, -1.1f,.2f, -1.1f,-.2f, .2f,.2f, 0},
            {30, -40,0,18,-4,0,24,    -.6f, -.4f,1.4f, -.4f,-1.4f, .6f,.1f, 3},
            {40, -50,360,21,-4,0,24,  -.7f, -.2f,1.7f, -.2f,-1.7f, .1f,.7f, 2},
            {46, -90,360,3,-12,0,24,  .4f, -2.6f,1.0f, -2.4f,-1.0f, -.4f,.4f, 1},
            {51, -80,360,9,-14,0,24,  -.3f, -2.4f,1.1f, -2.2f,-1.1f, -.8f,.6f, 0},
            {56, -90,360,3,-15,0,24,  0, -2.5f,1.1f, -2.3f,-1.1f, -.1f,.2f, 0},
            {80, -90,360,3,-15,0,24,  0, -2.5f,1.1f, -2.3f,-1.1f, -.1f,.2f, 0}},
        {
            {0,  0,0,0,0,0,24,        0, 0,0, 0,0, 0,0, 0},
            {8,  0,0,0,0,0,24,        0, -.9f,.2f, -.9f,-.2f, 0,0, 0},
            {10, 24,-15,0,-4,0,24,    .6f, -1.1f,.3f, -1.1f,-.3f, .3f,.2f, 1},
            {19, -16,50,0,-6,0,24,    -.7f, -.8f,1.1f, -.8f,-1.1f, -.4f,.3f, 1},
            {25, 0,20,0,-6,0,24,      .3f, -.2f,.3f, -.2f,-.3f, 0,0, 0},
            {28, -25,-390,8,-10,0,24, -.6f, -1.6f,1.5f, -1.6f,-1.5f, -.6f,.4f, 1},
            {38, 5,-360,-2,-10,0,24,  .5f, -.1f,.3f, -.1f,-.3f, .2f,-.2f, 0},
            {44, -50,-360,28,-10,0,12,-.6f, -2.2f,1.3f, -2.2f,-1.3f, -.6f,.3f, 1},
            {50, -95,-360,20,-10,0,12,.5f, -.5f,1.2f, -.5f,-1.2f, -1.2f,-.8f, 1},
            {55, -90,-360,3,-14,0,24, .3f, -2.6f,1.1f, -2.4f,-1.1f, -.4f,.3f, 1},
            {80, -90,-360,3,-14,0,24, 0, -2.6f,1.1f, -2.3f,-1.1f, -.1f,.2f, 0}},
        {
            {0,  0,0,0,0,0,24,        0, 0,0, 0,0, 0,0, 0},
            {14, 0,0,0,0,0,24,        -.4f, -.4f,.2f, -.4f,-.2f, 0,0, 0},
            {30, -6,0,0,-2,0,24,      -.9f, -2.2f,-.4f, -2.2f,.4f, -.2f,.3f, 0},
            {36, -90,0,2,-8,0,24,     .6f, -2.8f,1.3f, -2.8f,-1.3f, -.7f,.7f, 1},
            {42, -78,25,11,-9,0,24,   -.4f, -2.2f,1.5f, -2.2f,-1.5f, -1.2f,.9f, 0},
            {48, -90,30,1,-9,0,24,    0, -2.7f,1.2f, -2.4f,-1.2f, -.3f,.3f, 1},
            {76, -90,30,1,-9,0,24,    0, -2.7f,1.2f, -2.4f,-1.2f, -.3f,.3f, 0}},
        {
            {0,  0,0,0,0,0,24,        0, 0,0, 0,0, 0,0, 0},
            {8,  0,0,0,0,0,24,        0, -.9f,.2f, -.9f,-.2f, 0,0, 0},
            {10, 30,0,2,-7,0,24,      .6f, -1.2f,.3f, -1.2f,-.3f, .5f,.3f, 1},
            {18, 12,0,0,-12,0,24,     .3f, -.6f,.4f, -.6f,-.4f, -.4f,.4f, 0},
            {36, 2,0,0,-12,0,24,      -.2f, -.4f,.3f, -.4f,-.3f, 0,0, 0},
            {38, -24,40,2,-16,0,24,   -.6f, -1.6f,1.2f, -.5f,-.9f, -.6f,.3f, 1},
            {46, 10,-15,-8,-16,0,24,  .6f, -.9f,0, -.9f,0, .9f,1.1f, 0},
            {52, 8,0,-10,-16,0,24,    .4f, -.9f,0, -.9f,0, 1.45f,1.35f, 0},
            {54, -45,0,2,-20,0,24,    -.8f, -2.4f,1.2f, -2.4f,-1.2f, -.4f,.4f, 1},
            {60, -90,0,3,-22,0,24,    .3f, -2.6f,1.1f, -2.4f,-1.1f, -.2f,.2f, 1},
            {78, -90,0,3,-22,0,24,    0, -2.6f,1.1f, -2.3f,-1.1f, -.1f,.2f, 0}},
        { // beg: knocked flat, crawl away, plead on their knees
            {0,  0,0,0,0,0,24,        0, 0,0, 0,0, 0,0, 0},
            {8,  6,0,0,0,0,24,        0, -1.0f,.2f, -1.0f,-.2f, 0,0, 0},
            {12, -45,0,7,-9,0,24,     -.7f, -2.2f,1.3f, -2.2f,-1.3f, -1.1f,.3f, 1},
            {19, -90,0,2,-16,0,24,    .4f, -2.6f,1.2f, -2.4f,-1.2f, -.3f,.3f, 0},
            {28, -58,0,-1,-19,0,24,   .6f, .9f,.4f, .9f,-.4f, -1.3f,-.6f, 0},
            {36, -64,8,0,-23,0,24,    .7f, 1.1f,.4f, .5f,-.4f, -.7f,-1.5f, 0},
            {44, -55,-8,0,-27,0,24,   .6f, .6f,.4f, 1.2f,-.4f, -1.5f,-.7f, 0},
            {52, -25,0,-7,-28,0,24,   0, -1.6f,.6f, -1.6f,-.6f, .3f,.9f, 0},
            {60, 8,0,-10,-28,0,24,    -.5f, -2.3f,.2f, -2.3f,-.2f, 1.45f,1.35f, 0},
            {68, 68,0,-10,-28,0,24,   .5f, -2.9f,-.2f, -2.9f,.2f, 1.45f,1.35f, 0},
            {76, 12,0,-10,-28,0,24,   -.7f, -1.9f,-.6f, -1.9f,.6f, 1.45f,1.35f, 0},
            {84, 4,-30,-10,-28,0,24,  -.5f, -2.1f,-.6f, -2.1f,.6f, 1.45f,1.35f, 0},
            {92, 10,-68,-10,-28,0,24, -.7f, -1.7f,-.6f, -1.7f,.6f, 1.45f,1.35f, 0},
            {100,-18,-68,-10,-29,0,24,-.6f, -2.8f,.5f, -2.8f,-.5f, 1.45f,1.35f, 0},
            {104,-14,-60,-10,-30,0,24,0, -1.0f,1.0f, -1.0f,-1.0f, 1.45f,1.35f, 1},
            {120,-4,-60,-10,-30,0,24, 0, -.1f,.2f, -.1f,-.2f, 1.45f,1.35f, 0},
            {132,90,-60,3,-30,0,24,   0, -2.8f,.4f, -.2f,-.5f, .1f,-.1f, 1},
            {146,90,-60,3,-30,0,24,   0, -2.8f,.4f, -.2f,-.5f, .1f,-.1f, 0}},
        { // air: launched, juggled, spiked
            {0,  0,0,0,0,0,24,        0, 0,0, 0,0, 0,0, 0},
            {8,  6,0,0,0,0,24,        0, -1.0f,.2f, -1.0f,-.2f, 0,0, 0},
            {10, -30,0,6,-4,0,12,     -.8f, -1.8f,1.0f, -1.8f,-1.0f, -.5f,.2f, 1},
            {24, -100,0,34,-6,0,12,   -.4f, -2.4f,1.3f, -2.4f,-1.3f, -.9f,-.2f, 0},
            {30, -60,60,36,-6,0,12,   .5f, -.6f,1.5f, -.6f,-1.5f, -.3f,-1.0f, 1},
            {40, -95,120,34,-8,0,12,  -.4f, -2.2f,1.2f, -2.2f,-1.2f, -.7f,.3f, 0},
            {48, -40,180,26,-10,0,12, .7f, -2.8f,.6f, -2.8f,-.6f, -1.4f,-1.1f, 1},
            {55, -90,180,3,-14,0,24,  0, -2.7f,1.2f, -2.5f,-1.2f, -.4f,.3f, 1},
            {60, -82,180,8,-14,0,24,  -.3f, -2.4f,1.2f, -2.3f,-1.2f, -.8f,.6f, 0},
            {65, -90,180,3,-14,0,24,  0, -2.6f,1.2f, -2.4f,-1.2f, -.1f,.2f, 0},
            {80, -90,180,3,-14,0,24,  0, -2.6f,1.2f, -2.4f,-1.2f, -.1f,.2f, 0}},
        { // circle: lose both arms, then the head
            {0,  0,0,0,0,0,24,        0, 0,0, 0,0, 0,0, 0},
            {64, 0,-360,0,0,0,24,     0, -.2f,.2f, 0,-.1f, 0,0, 0},
            {69, 8,-360,-2,2,0,24,    0, -2.4f,.4f, -.6f,-.4f, -.6f,.4f, 0},
            {72, -12,-320,1,-4,0,24,  -.6f, -1.0f,1.3f, -1.2f,-1.0f, -.5f,.3f, 1},
            {84, 6,-360,-2,-4,0,24,   .5f, -.2f,.3f, -1.4f,.5f, .2f,-.2f, 0},
            {90, -16,-400,1,-6,0,24,  -.7f, -1.0f,1.3f, -1.0f,-1.3f, -.5f,.3f, 1},
            {100,18,-360,-10,-6,0,24, .6f, 0,0, 0,0, 1.45f,1.35f, 0},
            {108,-12,-360,-10,-7,0,24,0, 0,0, 0,0, 1.45f,1.35f, 1},
            {118,0,-360,-10,-7,0,24,  0, 0,0, 0,0, 1.45f,1.35f, 0},
            {130,90,-360,3,-7,0,24,   0, 0,0, 0,0, .1f,-.1f, 1},
            {136,90,-360,3,-7,0,24,   0, 0,0, 0,0, .1f,-.1f, 0}},
        {{0, 0,0,0,0,0,24, 0, 0,0, 0,0, 0,0, 0},
            {96, 0,0,0,0,0,24, 0, 0,0, 0,0, 0,0, 0}},
        {{0, 0,0,0,0,0,24, 0, 0,0, 0,0, 0,0, 0},
            {84, 0,0,0,0,0,24, 0, 0,0, 0,0, 0,0, 0}},
        {{0, 0,0,0,0,0,24, 0, 0,0, 0,0, 0,0, 0},
            {80, 0,0,0,0,0,24, 0, 0,0, 0,0, 0,0, 0}}
    };

    // Openings where the victim fights back. Same columns as above. 0 = no fight.
    static final int STYLES = 12, INTROS = 3;
    private static final int[] INTRO_LENGTH = {0, 46, 42};
    private static final int[][] INTRO_IMPACTS = {{}, {20, 33}, {26}};

    private static final float[][][] INTRO_ATTACKER = {
        {},
        { // duck the swing, clash blades, kick them back
            {0,  0,0,0,0,0,24,        0, 0,0, 0,0, 0,0, 0},
            {6,  -16,0,0,-7,0,24,     0, -.4f,.5f, -.4f,-.5f, -.5f,.4f, 0},
            {11, 42,-25,-7,-5,6,24,   -.6f, .6f,.5f, -1.0f,-.4f, -1.3f,.9f, 1},
            {16, -8,-60,0,0,3,24,     0, .5f,.8f, -1.2f,0, -.5f,.5f, 0},
            {20, 16,15,-1,5,0,24,     0, -2.1f,-.1f, -.9f,.4f, -.9f,.8f, 1},
            {26, -14,-10,0,-3,0,24,   0, -2.5f,.5f, -.3f,-.7f, -.3f,.5f, 3},
            {33, -24,20,1,7,0,24,     0, .6f,.7f, .6f,-.7f, -1.8f,.25f, 1},
            {39, 6,-20,-2,2,0,24,     0, -.9f,.8f, -.4f,-.4f, -.5f,.5f, 0},
            {46, 0,0,0,0,0,24,        0, 0,0, 0,0, 0,0, 0}},
        { // sidestep two wild swings, then headbutt
            {0,  0,0,0,0,0,24,        0, 0,0, 0,0, 0,0, 0},
            {8,  8,40,0,2,13,24,      0, .5f,.6f, -.8f,-.3f, -.7f,.6f, 3},
            {14, 4,20,0,2,13,24,      0, .5f,.6f, -.5f,-.3f, -.4f,.4f, 0},
            {19, 38,-45,-7,3,-12,24,  -.5f, .8f,.7f, .8f,-.7f, -1.3f,1.0f, 1},
            {22, -26,0,0,1,0,24,      -.7f, .7f,.5f, .7f,-.5f, -.4f,.4f, 0},
            {26, 38,0,-2,9,0,24,      .3f, .9f,.4f, .9f,-.4f, -.8f,.8f, 1},
            {34, -6,0,0,3,0,24,       0, -.3f,.3f, -.3f,-.3f, -.2f,.2f, 0},
            {42, 0,0,0,0,0,24,        0, 0,0, 0,0, 0,0, 0}}
    };

    private static final float[][][] INTRO_VICTIM = {
        {},
        {
            {0,  0,0,0,0,0,24,        0, 0,0, 0,0, 0,0, 0},
            {6,  -12,-45,0,1,0,24,    0, -3.1f,.5f, -.8f,-.4f, -.3f,.4f, 0},
            {11, 26,55,-2,8,0,24,     .2f, -.4f,-.5f, .7f,-.7f, -1.0f,.7f, 1},
            {16, -4,-65,0,5,0,24,     0, -1.5f,1.6f, -.9f,0, -.6f,.5f, 0},
            {20, 16,20,-1,6,0,24,     0, -2.0f,-.2f, -1.0f,.3f, -.9f,.8f, 1},
            {26, -16,-15,0,-2,0,24,   -.3f, -2.7f,.8f, -.2f,-.8f, -.4f,.5f, 3},
            {33, 40,0,4,-11,0,24,     .6f, -1.2f,1.1f, -1.2f,-1.1f, .7f,-.3f, 1},
            {40, 14,25,-3,-7,0,24,    .4f, -.4f,.5f, -1.0f,-.2f, .4f,-.4f, 0},
            {46, 0,0,0,0,0,24,        0, 0,0, 0,0, 0,0, 0}},
        {
            {0,  0,0,0,0,0,24,        0, 0,0, 0,0, 0,0, 0},
            {4,  -12,-50,0,1,0,24,    0, -3.0f,.7f, -.5f,-.5f, -.4f,.5f, 0},
            {9,  30,50,-2,10,0,24,    .2f, -.4f,-.5f, .8f,-.6f, -1.1f,.8f, 1},
            {14, -6,75,0,9,0,24,      0, -1.6f,1.6f, -.6f,-.4f, -.5f,.5f, 0},
            {19, 20,-60,-2,11,0,24,   0, -1.5f,-.6f, .5f,-.8f, -.9f,.8f, 1},
            {23, 10,-40,0,8,0,24,     0, -1.2f,0, -.4f,-.4f, -.3f,.3f, 0},
            {26, -34,0,3,-9,0,24,     -.8f, -1.8f,1.3f, -1.8f,-1.3f, -1.0f,.4f, 1},
            {34, 16,0,-3,-8,0,24,     .6f, -2.3f,-.3f, -2.3f,.3f, .4f,-.3f, 0},
            {42, 0,0,0,0,0,24,        0, 0,0, 0,0, 0,0, 0}}
    };

    private static final float[][][][] FRAMES = new float[2][STYLES * INTROS][][];

    static {
        for (int v = 0; v < STYLES * INTROS; v++) {
            FRAMES[0][v] = join(INTRO_ATTACKER[v / STYLES], ATTACKER[v % STYLES], INTRO_LENGTH[v / STYLES]);
            FRAMES[1][v] = join(INTRO_VICTIM[v / STYLES], VICTIM[v % STYLES], INTRO_LENGTH[v / STYLES]);
        }
    }

    private static float[][] join(float[][] first, float[][] second, int offset) {
        if (first.length == 0) return second;
        float[][] out = new float[first.length + second.length - 1][];
        System.arraycopy(first, 0, out, 0, first.length);
        for (int i = 1; i < second.length; i++) {
            float[] row = second[i].clone();
            row[0] += offset;
            out[first.length + i - 1] = row;
        }
        return out;
    }

    static int introLength(int variant) {
        return INTRO_LENGTH[variant / STYLES];
    }

    private static int[] impacts(int variant) {
        int[] intro = INTRO_IMPACTS[variant / STYLES];
        int[] main = IMPACTS[variant % STYLES];
        int[] all = new int[intro.length + main.length];
        System.arraycopy(intro, 0, all, 0, intro.length);
        for (int i = 0; i < main.length; i++) all[intro.length + i] = main[i] + introLength(variant);
        return all;
    }

    /** Animation time for a real age, pausing at each impact. */
    static float warp(int variant, float age) {
        float time = age;
        for (int impact : impacts(variant)) {
            if (time > impact) time = Math.max(impact, time - HITSTOP);
        }
        return time;
    }

    /** Length in real ticks, including the pauses. */
    static int length(int variant) {
        float[][] frames = FRAMES[0][variant];
        return (int) frames[frames.length - 1][0] + HITSTOP * impacts(variant).length;
    }

    /** Speed through a key: zero where the motion turns around, so nothing overshoots. */
    private static float tangent(float[] prev, float[] key, float[] next, int i) {
        if (key[0] <= prev[0] || next[0] <= key[0]) return 0f;
        float in = (key[i] - prev[i]) / (key[0] - prev[0]);
        float out = (next[i] - key[i]) / (next[0] - key[0]);
        return in * out <= 0 ? 0f : 2 * in * out / (in + out);
    }

    /** Some finishers make no sense after a sword fight. */
    static int withIntro(int style, int intro) {
        return style == ARCHER || style == BEG || style >= CIRCLE ? style : style + STYLES * intro;
    }

    /**
     * Both walk one lap round the point between them, facing each other, widening then closing.
     * Each is calculated in its own frame, which puts them on opposite sides.
     */
    private static float[] circle(float time) {
        float u = time / CIRCLE_TIME;
        float angle = (float) (Math.PI * 2) * u * u * (3 - 2 * u);
        float centre = 8.8f;
        float radius = centre + 20f * (float) Math.sin(Math.PI * u);
        float stride = (float) Math.sin(time * 0.45f) * 0.65f * (float) Math.min(1.0, Math.sin(Math.PI * u) * 2);
        return new float[] {
                4f, (float) -Math.toDegrees(angle), Math.abs(stride),
                centre - radius * (float) Math.cos(angle), radius * (float) Math.sin(angle), 24f,
                0f, -0.5f - stride * 0.3f, 0.35f, stride * 0.5f, -0.2f, stride, -stride
        };
    }

    private static final float GAP = 26f;   // extra distance at the start, in pixels
    private static final float KNOCK = 16f; // how far each big hit sends them

    private static float ease(float u) {
        u = Math.clamp(u, 0f, 1f);
        return u * u * (3 - 2 * u);
    }

    /**
     * How far the victim has been driven from where they stood, in pixels.
     * The circle duel has its own movement, so it is left alone.
     */
    static float travel(int variant, float time) {
        if (variant % STYLES >= CIRCLE) return 0f;
        float total = GAP;
        for (int impact : impacts(variant)) {
            // Impale and the opening stab of the blade must keep the two together.
            if (variant % STYLES == IMPALE && impact >= introLength(variant)) continue;
            total += KNOCK * ease((time - impact) / 5f);
        }
        return total;
    }

    static float[] sample(boolean victim, int variant, float time) {
        float[] out = keyframes(victim, variant, time);
        if (variant % STYLES >= CIRCLE) return out;
        if (victim) {
            out[3] -= travel(variant, time);
            return out;
        }
        // The attacker dashes across the gap, then leaps after them each time they are knocked away.
        out[3] += GAP * ease(time / 8f);
        float dash = (float) Math.sin(Math.PI * Math.clamp(time / 8f, 0f, 1f));
        out[0] += 22f * dash;
        out[4] += 12f * dash;
        int side = 1;
        for (int impact : impacts(variant)) {
            if (variant % STYLES == IMPALE && impact >= introLength(variant)) continue;
            float u = (time - impact - 2f) / 7f;
            out[3] += KNOCK * ease(u);
            float hop = (float) Math.sin(Math.PI * Math.clamp(u, 0f, 1f));
            out[2] += 7f * hop;
            out[4] += 9f * hop * side; // curve in from alternate sides
            side = -side;
        }
        return out;
    }

    private static float mix(float a, float b, float u) {
        return a + (b - a) * ease(u);
    }

    /** Position on a ring round a point {@code centre} pixels ahead, facing the middle. */
    private static void orbit(float[] out, float centre, float radius, double angle) {
        out[1] = (float) -Math.toDegrees(angle);
        out[3] = centre - radius * (float) Math.cos(angle);
        out[4] = radius * (float) Math.sin(angle);
    }

    private static float[] stand() {
        float[] out = new float[CHANNELS];
        out[5] = 24f;
        return out;
    }

    /** Grab them by the ankles, spin three times, let go. */
    private static float[] swing(boolean victim, float time) {
        float[] o = stand();
        float u = Math.clamp((time - 14f) / 50f, 0f, 1f);
        double angle = Math.PI * 6 * u * u;
        if (!victim) {
            o[1] = (float) -Math.toDegrees(angle);
            float grab = ease((time - 6f) / 8f) * (1 - ease((time - 64f) / 10f));
            o[0] = mix(0, 28, time / 10f) * (1 - ease((time - 12f) / 6f)) - 14f * grab * ease(u * 4);
            o[7] = o[9] = -1.35f * grab;
            o[11] = -0.5f * grab;
            o[12] = 0.5f * grab;
        } else if (time < 14f) { // legs swept
            o[0] = mix(0, -90, (time - 6f) / 8f);
            o[2] = mix(0, 10, (time - 6f) / 8f);
            o[3] = mix(0, 9.6f, (time - 6f) / 8f);
        } else if (time < 64f) {
            orbit(o, 17.6f, 8f, angle);
            o[0] = -90f;
            o[2] = 10f + 6f * (float) Math.sin(angle) * u;
            o[7] = o[9] = -2.9f;
            o[8] = 0.5f;
            o[10] = -0.5f;
        } else { // thrown, bouncing once
            float f = time - 64f;
            o[0] = -90f - mix(0, 360, f / 16f);
            o[3] = mix(9.6f, -60, f / 16f);
            o[2] = f < 16f ? 10f + 28f * (float) Math.sin(Math.PI * f / 16f) - 7f * f / 16f
                    : 3f + 7f * (float) Math.abs(Math.sin(Math.PI * Math.min(1f, (f - 16f) / 8f)));
            o[7] = o[9] = -2.6f;
            o[8] = 1.1f;
            o[10] = -1.1f;
        }
        return o;
    }

    /** Lift them into the air and call lightning down. */
    private static float[] storm(boolean victim, float time) {
        float[] o = stand();
        if (!victim) {
            float raise = ease((time - 6f) / 14f);
            float strike = ease((time - 42f) / 4f);
            o[0] = -8f * raise + 24f * strike;
            o[2] = -3f * strike;
            o[6] = -0.6f * raise * (1 - strike);
            o[7] = -3.1f * raise + 2.5f * strike;
            o[9] = -1.5f * raise * (1 - strike);
            o[11] = -0.5f * strike;
            o[12] = 0.5f * raise;
        } else {
            float rise = ease((time - 10f) / 30f);
            float fall = Math.clamp((time - 46f) / 9f, 0f, 1f);
            float shake = time > 40f && time < 46f ? (float) Math.sin(time * 5f) : 0f;
            o[2] = 34f * rise * (1 - fall * fall) + 3f * fall;
            o[1] = 360f * rise + shake * 20f;
            o[5] = 24f - 12f * rise * (1 - fall);
            o[0] = -20f * rise * (1 - fall) - 90f * fall;
            o[6] = -0.8f * rise;
            o[7] = o[9] = -0.4f * rise - 2.2f * fall;
            o[8] = 1.5f * rise + shake * 0.3f;
            o[10] = -o[8];
            o[11] = 0.3f * rise + shake * 0.6f;
            o[12] = -o[11];
        }
        return o;
    }

    /** The attacker flickers round them, cutting from every side, then takes the head. */
    private static float[] blink(boolean victim, float time) {
        float[] o = stand();
        int step = (int) Math.clamp((time - 4f) / 8f, 0f, 5f);
        float f = time - 4f - step * 8f; // time within this cut
        if (!victim) {
            double[] sides = {0, 1.9, 4.4, 1.0, 3.14, 6.28};
            orbit(o, 17.6f, time < 46f ? 18f : 17.6f, sides[step]);
            float cut = ease((f - 4f) / 4f);
            o[0] = 6f + 20f * cut;
            o[1] += mix(-50, 40, (f - 4f) / 4f);
            o[2] = -3f * cut;
            o[7] = -2.8f + 2.4f * cut;
            o[8] = step % 2 == 0 ? 0.8f : -0.4f;
            o[9] = 0.5f;
            o[11] = -0.9f;
            o[12] = 0.8f;
        } else if (time < 54f) {
            float jolt = time > 12f ? 1 - ease(((time - 12f) % 8f) / 6f) : 0f;
            int way = step % 2 == 0 ? 1 : -1;
            o[0] = -18f * jolt * way;
            o[1] = 30f * jolt * way;
            o[6] = -0.6f * jolt;
            o[7] = o[9] = -0.5f - 0.9f * jolt;
            o[8] = 0.3f + jolt;
            o[10] = -o[8];
        } else {
            float knees = ease((time - 56f) / 8f);
            float fall = ease((time - 68f) / 7f);
            o[2] = -10f * knees * (1 - fall) + 3f * fall;
            o[0] = 90f * fall;
            o[11] = 1.45f * knees * (1 - fall);
            o[12] = 1.35f * knees * (1 - fall);
            o[7] = -2.8f * fall;
        }
        return o;
    }

    /** Layers a celebration over the last pose. Kinds: raise, bow, twirl, dance. */
    static void taunt(float[] o, int kind, float t) {
        float in = ease(t / 10f);
        float beat = (float) Math.sin(t * 0.55f);
        float lean = 0, lift = 0, head = 0, right = 0, rightOut = 0.1f, left = 0, leftOut = -0.1f;
        switch (kind) {
            case 0 -> { lean = -8; head = -0.4f; right = -3.0f + beat * 0.15f; leftOut = -0.5f; }
            case 1 -> { lean = 38; head = 0.4f; right = -0.4f; rightOut = 0.9f; left = -1.2f; leftOut = 0.7f; }
            case 2 -> { right = -1.6f; rightOut = 0.6f + beat; o[1] += 360f * ease(t / 30f); }
            default -> {
                lift = Math.abs(beat) * 5; right = -2.4f - beat * 0.7f; left = -2.4f + beat * 0.7f;
                rightOut = 0.4f; leftOut = -0.4f; o[1] += beat * 30 * in;
            }
        }
        float[] target = {lean, lift, head, right, rightOut, left, leftOut, 0f, 0f};
        int[] channel = {0, 2, 6, 7, 8, 9, 10, 11, 12};
        for (int i = 0; i < channel.length; i++) {
            o[channel[i]] += (target[i] - o[channel[i]]) * in;
        }
    }

    private static float[] keyframes(boolean victim, int variant, float time) {
        if (variant % STYLES == CIRCLE && time < CIRCLE_TIME) return circle(time);
        if (variant % STYLES == SWING) return swing(victim, time);
        if (variant % STYLES == STORM) return storm(victim, time);
        if (variant % STYLES == BLINK) return blink(victim, time);
        float[][] frames = FRAMES[victim ? 1 : 0][variant];
        int next = 0;
        while (next < frames.length && frames[next][0] <= time) next++;
        float[] a = frames[Math.max(0, next - 1)];
        float[] b = frames[Math.min(frames.length - 1, next)];
        float t = b[0] > a[0] ? Math.clamp((time - a[0]) / (b[0] - a[0]), 0f, 1f) : 0f;
        int ease = (int) b[CHANNELS + 1];
        float[] out = new float[CHANNELS];
        if (ease == 1 || ease == 3) { // strikes: accelerate in, or overshoot and settle
            float k = ease == 1 ? t * t * (0.4f + 0.6f * t) * (2 - t) + t * t * (t - 1) * 0.6f
                    : 1 + 2.7f * (t - 1) * (t - 1) * (t - 1) + 1.7f * (t - 1) * (t - 1);
            for (int i = 0; i < CHANNELS; i++) out[i] = a[i + 1] + (b[i + 1] - a[i + 1]) * k;
            return out;
        }
        // Everything else flows through the keys without stopping at each one.
        float[] before = frames[Math.max(0, next - 2)];
        float[] after = frames[Math.min(frames.length - 1, next + 1)];
        float span = b[0] - a[0];
        float t2 = t * t, t3 = t2 * t;
        for (int i = 1; i <= CHANNELS; i++) {
            float m0 = tangent(before, a, b, i) * span, m1 = tangent(a, b, after, i) * span;
            out[i - 1] = (2 * t3 - 3 * t2 + 1) * a[i] + (t3 - 2 * t2 + t) * m0
                    + (-2 * t3 + 3 * t2) * b[i] + (t3 - t2) * m1;
        }
        return out;
    }
}
