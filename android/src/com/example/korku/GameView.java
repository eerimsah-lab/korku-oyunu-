package com.example.korku;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import android.os.Vibrator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Random;

public class GameView extends View {
    static final int RW = 480, RH = 270, TS = 64;
    static final int ST_TITLE = 0, ST_PLAYING = 1, ST_NOTE = 2, ST_DEAD = 3,
            ST_LEVELEND = 4, ST_WIN = 5, ST_JUMPSCARE = 6, ST_PAUSE = 7;

    final int[] buf = new int[RW * RH];
    final float[] zBuf = new float[RW];
    final Bitmap frame = Bitmap.createBitmap(RW, RH, Bitmap.Config.ARGB_8888);
    final Paint bp = new Paint();
    final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Random R = new Random();

    int[] T_WALL, T_WOOD, T_BRICK, T_STONE, T_DOOR;
    int[] S_MONSTER, S_KEY, S_BATT, S_NOTE;
    Bitmap monsterBmp;
    int[][] wallTex;

    final String[] names = {"Bodrum Katı", "Harabe Koridorlar", "Karanlığın Kalbi"};
    final int[] defs = {1, 3, 4};
    final String[][] maps = {
            {
                    "################",
                    "#P.....#.......#",
                    "#......#...N...#",
                    "#..##..#.......#",
                    "#..##..#..##...#",
                    "#......#..##...#",
                    "#..M...#.......#",
                    "#......#.......#",
                    "####.###.......#",
                    "#......#.......#",
                    "#..B...#...##..#",
                    "#......#...##..#",
                    "#..............#",
                    "#..N...#...M..K#",
                    "#......#.......D",
                    "################"
            },
            {
                    "################",
                    "#P...#.........#",
                    "#....#.......N.#",
                    "#.M..#.##......#",
                    "#....#.##......#",
                    "#....#.........#",
                    "#....#.........#",
                    "#............#.#",
                    "#...........####",
                    "#.........#....#",
                    "#..##.....#....#",
                    "#..##.....#....#",
                    "#......M..#....#",
                    "#.N.....B.#....#",
                    "#.........#..K.D",
                    "################"
            },
            {
                    "################",
                    "#P..#....K....N#",
                    "#...#........###",
                    "#...#..####....#",
                    "#...#..........#",
                    "#...#..........#",
                    "#.M.#..........#",
                    "#...#......#...#",
                    "#...#......#...#",
                    "#..........#...#",
                    "#.......M..#...#",
                    "#..........#...#",
                    "#....####..#...#",
                    "#..........#.M.#",
                    "#N....B....#...#",
                    "#######D########"
            }
    };
    final String[][] notes = {
            {
                    "Günlük, 12 Ekim 1998: \"Efe yine kabus görüyor. Gece yarısı ağlayarak uyandı, 'beyaz yüzlü'yü gördüğünü söyledi.\"",
                    "Duvar yazısı: \"ANAHTAR KIRIK KALBİN ARKASINDA SAKLI. ONA YAKLAŞMA.\""
            },
            {
                    "Günlük, 14 Ekim 1998: \"Bodrumda çamaşır makinesinin arkasında sesler duyuyorum. Kimse yok. Ama biri var.\"",
                    "Not: \"Piller bitiyor. Feneri kısık tut. O karanlığı seviyor.\""
            },
            {
                    "Son sayfa: \"Onu mühürlemek için evin kalbine inmeli. Anahtar üç kilidi de açar. Ben gidemedim. Sen git.\"",
                    "Çocuk çizimi: siyah bir ev, pencerede iki kırmızı nokta. Altında: \"BEN BURDAYIM EFE.\""
            }
    };

    int[][] grid;
    int levelIdx = 0;
    float px = 1.5f, py = 1.5f, pa = 0;
    final ArrayList<float[]> monsters = new ArrayList<>();
    final ArrayList<Item> items = new ArrayList<>();
    boolean hasKey = false, flashlight = true;
    int battery = 100, notesFound = 0;
    float playTime = 0;
    volatile int state = ST_TITLE;
    String toast = "";
    float toastT = 0, jumpT = 0, heartT = 0, stepT = 0, ambientT = 3, lightF = 1, danger = 0;
    String currentNote = "";
    String winStats = "";

    int joyId = -1, lookId = -1;
    float joyOX, joyOY, joyFX, joyFY, lookLastX, lookAccum;

    Thread thread;
    volatile boolean running = true;

    static class Item {
        float x, y, scale;
        int type;
        int[] spr;
        String text;
        boolean taken = false;

        Item(float x, float y, int type, int[] spr, float scale, String text) {
            this.x = x; this.y = y; this.type = type; this.spr = spr; this.scale = scale; this.text = text;
        }
    }

    static class Sprite {
        float x, y, scale;
        boolean bob;
        int[] spr;
        int size;

        Sprite(float x, float y, int[] spr, int size, float scale, boolean bob) {
            this.x = x; this.y = y; this.spr = spr; this.size = size; this.scale = scale; this.bob = bob;
        }
    }

    interface Drawer {
        void draw(Canvas c);
    }

    public GameView(Context c) {
        super(c);
        bp.setFilterBitmap(false);
        buildTextures();
        loadLevel(0);
    }

    private int[] makeTex(int size, Drawer d) {
        Bitmap bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bm);
        d.draw(cv);
        int[] px = new int[size * size];
        bm.getPixels(px, 0, size, 0, 0, size, size);
        bm.recycle();
        return px;
    }

    private void noise(Canvas c, int n, int alpha) {
        Paint p = new Paint();
        for (int i = 0; i < n; i++) {
            int v = R.nextInt(70);
            p.setColor(Color.argb(alpha, v, v, v));
            c.drawRect(R.nextInt(62), R.nextInt(62), R.nextInt(62) + 2, R.nextInt(62) + 2, p);
        }
    }

    private void buildTextures() {
        T_WALL = makeTex(64, c -> {
            c.drawColor(Color.rgb(106, 95, 73));
            Paint p = new Paint();
            for (int x = 0; x < 64; x += 16) {
                p.setColor(x % 32 == 0 ? Color.rgb(115, 103, 80) : Color.rgb(93, 83, 64));
                c.drawRect(x, 0, x + 8, 64, p);
            }
            for (int i = 0; i < 40; i++) {
                p.setColor(Color.argb(R.nextInt(120), 30, 25, 15));
                c.drawCircle(R.nextInt(64), R.nextInt(64), R.nextInt(6) + 1, p);
            }
            noise(c, 300, 60);
        });
        T_WOOD = makeTex(64, c -> {
            c.drawColor(Color.rgb(74, 53, 36));
            Paint p = new Paint();
            for (int y = 0; y < 64; y += 16) {
                p.setColor(Color.rgb(84, 60, 40));
                c.drawRect(0, y, 64, y + 14, p);
                p.setColor(Color.rgb(44, 30, 18));
                c.drawRect(0, y + 14, 64, y + 16, p);
            }
            noise(c, 200, 50);
        });
        T_BRICK = makeTex(64, c -> {
            c.drawColor(Color.rgb(58, 58, 58));
            Paint p = new Paint();
            for (int y = 0; y < 64; y += 16) {
                for (int x = -((y / 16) % 2) * 16; x < 64; x += 32) {
                    p.setColor(Color.rgb(90 + R.nextInt(25), 55 + R.nextInt(15), 45 + R.nextInt(10)));
                    c.drawRect(x + 1, y + 1, x + 31, y + 15, p);
                }
            }
            noise(c, 300, 60);
        });
        T_STONE = makeTex(64, c -> {
            c.drawColor(Color.rgb(46, 50, 48));
            Paint p = new Paint();
            for (int i = 0; i < 26; i++) {
                p.setColor(Color.rgb(50 + R.nextInt(30), 55 + R.nextInt(30), 52 + R.nextInt(25)));
                c.drawRect(R.nextInt(56), R.nextInt(58), R.nextInt(56) + 14, R.nextInt(58) + 10, p);
            }
            noise(c, 400, 70);
        });
        T_DOOR = makeTex(64, c -> {
            c.drawColor(Color.rgb(44, 30, 18));
            Paint p = new Paint();
            p.setColor(Color.rgb(74, 50, 32));
            c.drawRect(6, 4, 58, 60, p);
            p.setColor(Color.rgb(36, 23, 8));
            c.drawRect(12, 10, 52, 12, p);
            c.drawRect(12, 30, 52, 32, p);
            c.drawRect(12, 36, 52, 38, p);
            c.drawRect(12, 56, 52, 58, p);
            p.setColor(Color.rgb(200, 164, 74));
            c.drawCircle(50, 32, 3, p);
            noise(c, 150, 50);
        });
        wallTex = new int[][]{T_WALL, T_WOOD, T_BRICK, T_STONE};

        S_MONSTER = makeTex(64, c -> {
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            Path path = new Path();
            p.setColor(Color.rgb(12, 12, 16));
            path.moveTo(32, 2); path.lineTo(54, 62); path.lineTo(10, 62); path.close();
            c.drawPath(path, p);
            p.setColor(Color.rgb(23, 23, 31));
            path.reset();
            path.moveTo(32, 8); path.lineTo(46, 60); path.lineTo(18, 60); path.close();
            c.drawPath(path, p);
            p.setColor(Color.rgb(184, 180, 168));
            c.drawOval(new RectF(22, 8, 42, 32), p);
            p.setColor(Color.BLACK);
            c.drawOval(new RectF(25.5f, 14.5f, 30.5f, 21.5f), p);
            c.drawOval(new RectF(33.5f, 14.5f, 38.5f, 21.5f), p);
            p.setColor(Color.rgb(255, 42, 42));
            c.drawCircle(28, 18, 1.5f, p);
            c.drawCircle(36, 18, 1.5f, p);
            p.setColor(Color.rgb(26, 5, 5));
            c.drawOval(new RectF(29, 24, 35, 32), p);
            p.setColor(Color.rgb(184, 180, 168));
            p.setStrokeWidth(1);
            for (int i = -2; i <= 2; i++) {
                c.drawLine(32 + i * 3, 25, 32 + i * 3, 31, p);
            }
        });
        monsterBmp = Bitmap.createBitmap(S_MONSTER, 0, 64, 64, 64, Bitmap.Config.ARGB_8888);

        S_KEY = makeTex(32, c -> {
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setColor(Color.rgb(255, 215, 0));
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(4);
            c.drawCircle(10, 10, 6, p);
            c.drawLine(14, 14, 26, 26, p);
            c.drawLine(22, 22, 26, 18, p);
            c.drawLine(25, 25, 29, 21, p);
        });
        S_BATT = makeTex(32, c -> {
            Paint p = new Paint();
            p.setColor(Color.rgb(34, 34, 34));
            c.drawRect(8, 6, 24, 28, p);
            p.setColor(Color.rgb(0, 255, 0));
            c.drawRect(8, 6, 24, 11, p);
            c.drawRect(13, 3, 19, 6, p);
            p.setTextSize(14);
            c.drawText("+", 12, 24, p);
        });
        S_NOTE = makeTex(32, c -> {
            Paint p = new Paint();
            p.setColor(Color.rgb(216, 208, 184));
            c.drawRect(6, 4, 26, 28, p);
            p.setColor(Color.rgb(136, 136, 136));
            for (int y = 9; y < 26; y += 4) c.drawLine(9, y, 23, y, p);
        });
    }

    public void loadLevel(int i) {
        levelIdx = i;
        grid = new int[maps[i].length][];
        monsters.clear();
        items.clear();
        hasKey = false;
        battery = 100;
        flashlight = true;
        danger = 0;
        px = 1.5f; py = 1.5f; pa = 0;
        int mw = 0;
        for (String r : maps[i]) mw = Math.max(mw, r.length());
        ArrayList<String> noteTexts = new ArrayList<>();
        Collections.addAll(noteTexts, notes[i]);
        for (int y = 0; y < maps[i].length; y++) {
            String row = maps[i][y];
            int[] r = new int[mw];
            for (int x = 0; x < mw; x++) {
                char ch = x < row.length() ? row.charAt(x) : '#';
                int t = 0;
                if (ch == '#') t = defs[i];
                else if (ch >= '1' && ch <= '4') t = ch - '0';
                else if (ch == 'D') t = 5;
                if (ch == 'P') { px = x + 0.5f; py = y + 0.5f; }
                else if (ch == 'M') monsters.add(new float[]{x + 0.5f, y + 0.5f, (float) (R.nextDouble() * 6.28), 0});
                else if (ch == 'K') items.add(new Item(x + 0.5f, y + 0.5f, 0, S_KEY, 0.45f, ""));
                else if (ch == 'B') items.add(new Item(x + 0.5f, y + 0.5f, 1, S_BATT, 0.45f, ""));
                else if (ch == 'N') items.add(new Item(x + 0.5f, y + 0.5f, 2, S_NOTE, 0.45f,
                        noteTexts.isEmpty() ? "..." : noteTexts.remove(0)));
                r[x] = t;
            }
            grid[y] = r;
        }
    }

    int tileAt(float x, float y) {
        int tx = (int) Math.floor(x), ty = (int) Math.floor(y);
        if (ty < 0 || ty >= grid.length) return 1;
        if (tx < 0 || tx >= grid[ty].length) return 1;
        return grid[ty][tx];
    }

    boolean solid(float x, float y) {
        return tileAt(x, y) >= 1;
    }

    void toast(String m) {
        toast = m;
        toastT = 2.6f;
    }

    void checkDoor(float x, float y) {
        if (tileAt(x, y) == 5) {
            if (hasKey) completeLevel();
            else toast("Kilitli! Anahtar gerekiyor.");
        }
    }

    void movePlayer(float dx, float dy) {
        if (!solid(px + dx, py)) px += dx; else checkDoor(px + dx, py);
        if (!solid(px, py + dy)) py += dy; else checkDoor(px, py + dy);
    }

    void die() {
        if (state != ST_PLAYING) return;
        state = ST_JUMPSCARE;
        jumpT = 0;
        Sfx.scare();
        try {
            Vibrator v = (Vibrator) getContext().getSystemService(Context.VIBRATOR_SERVICE);
            if (v != null) v.vibrate(400);
        } catch (Exception e) { }
    }

    void completeLevel() {
        Sfx.door();
        if (levelIdx >= maps.length - 1) {
            state = ST_WIN;
            int m = (int) (playTime / 60), s = (int) (playTime % 60);
            winStats = "Süre: " + m + " dk " + s + " sn • Not: " + notesFound + "/6";
        } else {
            state = ST_LEVELEND;
        }
    }

    void startGame() {
        notesFound = 0;
        playTime = 0;
        loadLevel(0);
        state = ST_PLAYING;
    }

    void update(float dt) {
        playTime += dt;
        if (toastT > 0) toastT -= dt;
        pa += lookAccum;
        lookAccum = 0;
        float dirX = (float) Math.cos(pa), dirY = (float) Math.sin(pa);
        float mag = (float) Math.hypot(joyFX, joyFY);
        boolean moving = false;
        if (mag > 0.05) {
            moving = true;
            float speed = (mag > 0.85f ? 4.2f : 2.6f) * Math.min(1, mag) * dt;
            float fwd = joyFY / mag, str = joyFX / mag;
            float mx = (dirX * fwd + (-dirY) * str) * speed;
            float my = (dirY * fwd + (dirX) * str) * speed;
            movePlayer(mx, my);
            if (state != ST_PLAYING) return;
        }
        if (moving) {
            stepT -= dt;
            if (stepT <= 0) { Sfx.step(); stepT = 0.38f; }
        }
        if (flashlight) {
            battery -= 1.0f * dt;
            if (battery <= 0) {
                battery = 0;
                flashlight = false;
                toast("Fener söndü! Pil bul.");
            }
        }
        lightF = 0.92f + R.nextFloat() * 0.16f;
        if (battery < 20 && flashlight && R.nextFloat() < 0.08f) lightF *= 0.3f;
        for (Item it : items) {
            if (it.taken) continue;
            if (Math.hypot(it.x - px, it.y - py) < 0.5) {
                it.taken = true;
                if (it.type == 0) {
                    hasKey = true;
                    Sfx.pickup();
                    toast("Anahtar alındı! Çıkış kapısına git.");
                } else if (it.type == 1) {
                    battery = Math.min(100, battery + 45);
                    Sfx.pickup();
                    toast("Pil +45");
                } else {
                    Sfx.note();
                    notesFound++;
                    currentNote = it.text;
                    state = ST_NOTE;
                    return;
                }
            }
        }
        float nearest = 99;
        for (float[] m : monsters) {
            float dx = px - m[0], dy = py - m[1];
            float dist = (float) Math.hypot(dx, dy);
            nearest = Math.min(nearest, dist);
            if (dist < 10) {
                float spd = (1.5f + levelIdx * 0.35f) * dt;
                float nx = dx / (dist == 0 ? 1 : dist), ny = dy / (dist == 0 ? 1 : dist);
                if (!solid(m[0] + nx * spd, m[1])) m[0] += nx * spd;
                if (!solid(m[0], m[1] + ny * spd)) m[1] += ny * spd;
                if (dist < 0.55f) { die(); return; }
            } else {
                m[3] -= dt;
                if (m[3] <= 0) {
                    m[3] = 1 + R.nextFloat() * 2;
                    m[2] = R.nextFloat() * 6.28f;
                }
                float wx = (float) Math.cos(m[2]) * 0.6f * dt;
                float wy = (float) Math.sin(m[2]) * 0.6f * dt;
                if (!solid(m[0] + wx, m[1])) m[0] += wx; else m[2] = R.nextFloat() * 6.28f;
                if (!solid(m[0], m[1] + wy)) m[1] += wy;
            }
        }
        danger = Math.max(0, 1 - nearest / 5);
        heartT -= dt;
        if (nearest < 7 && heartT <= 0) {
            Sfx.heart(0.05f + 0.25f * (1 - nearest / 7));
            heartT = Math.max(0.25f, nearest * 0.18f);
        }
        ambientT -= dt;
        if (ambientT <= 0) {
            Sfx.drone();
            ambientT = 5 + R.nextFloat() * 5;
        }
    }

    static int pack(int r, int g, int b) {
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    static int shade(int c, float light) {
        int r = (int) (((c >> 16) & 255) * light);
        int g = (int) (((c >> 8) & 255) * light);
        int b = (int) ((c & 255) * light);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    void render() {
        float dirX = (float) Math.cos(pa), dirY = (float) Math.sin(pa);
        float planeX = -dirY * 0.66f, planeY = dirX * 0.66f;
        float range = flashlight ? 13 : 4.5f;
        for (int y = 0; y < RH; y++) {
            int color;
            if (y < RH / 2) {
                float t = y / (float) (RH / 2);
                color = pack((int) (10 + 8 * t), (int) (10 + 8 * t), (int) (14 + 10 * t));
            } else {
                float t = (y - RH / 2) / (float) (RH / 2);
                color = pack((int) ((14 + 26 * t) * lightF), (int) ((11 + 20 * t) * lightF), (int) ((9 + 14 * t) * lightF));
            }
            Arrays_fill(y * RW, (y + 1) * RW, color);
        }
        for (int x = 0; x < RW; x++) {
            float cameraX = 2f * x / RW - 1;
            float rdx = dirX + planeX * cameraX, rdy = dirY + planeY * cameraX;
            int mapX = (int) px, mapY = (int) py;
            float ddx = Math.abs(1f / (rdx == 0 ? 1e-30f : rdx));
            float ddy = Math.abs(1f / (rdy == 0 ? 1e-30f : rdy));
            int stepX, stepY;
            float sdx, sdy;
            if (rdx < 0) { stepX = -1; sdx = (px - mapX) * ddx; }
            else { stepX = 1; sdx = (mapX + 1 - px) * ddx; }
            if (rdy < 0) { stepY = -1; sdy = (py - mapY) * ddy; }
            else { stepY = 1; sdy = (mapY + 1 - py) * ddy; }
            int side = 0, t = 0, guard = 0;
            while (guard++ < 64) {
                if (sdx < sdy) { sdx += ddx; mapX += stepX; side = 0; }
                else { sdy += ddy; mapY += stepY; side = 1; }
                t = tileAt(mapX + 0.5f, mapY + 0.5f);
                if (t >= 1) break;
            }
            float perp = side == 0
                    ? (mapX - px + (1 - stepX) / 2f) / (rdx == 0 ? 1e-30f : rdx)
                    : (mapY - py + (1 - stepY) / 2f) / (rdy == 0 ? 1e-30f : rdy);
            if (perp < 0.0001f) perp = 0.0001f;
            zBuf[x] = perp;
            float lineH = RH / perp;
            int y0 = (int) ((RH - lineH) / 2), y1 = (int) ((RH + lineH) / 2);
            int[] texture = t == 5 ? T_DOOR : wallTex[(t - 1) & 3];
            float wallX = side == 0 ? py + perp * rdy : px + perp * rdx;
            wallX -= (float) Math.floor(wallX);
            int texX = (int) (wallX * TS);
            if ((side == 0 && rdx > 0) || (side == 1 && rdy < 0)) texX = TS - texX - 1;
            float rayA = (float) Math.atan2(rdy, rdx);
            float ad = Math.abs(rayA - pa);
            if (ad > Math.PI) ad = (float) (2 * Math.PI - ad);
            float light = Math.max(0, 1.25f - perp / range);
            if (flashlight) light *= Math.max(0.12f, 1 - ad / 1.1f);
            if (side == 1) light *= 0.72f;
            light *= lightF;
            int ys = Math.max(0, y0), ye = Math.min(RH, y1);
            if (light <= 0.02f) {
                for (int y = ys; y < ye; y++) buf[y * RW + x] = 0xFF000000;
                continue;
            }
            float texStep = TS / lineH;
            float texPos = (ys - RH / 2f + lineH / 2) * texStep;
            for (int y = ys; y < ye; y++) {
                int texY = ((int) texPos) & 63;
                texPos += texStep;
                buf[y * RW + x] = shade(texture[texY * TS + texX], light);
            }
        }
        float invDet = 1f / (planeX * dirY - dirX * planeY);
        ArrayList<Sprite> list = new ArrayList<>();
        for (Item it : items) if (!it.taken) list.add(new Sprite(it.x, it.y, it.spr, it.spr == S_KEY || it.spr == S_BATT || it.spr == S_NOTE ? 32 : 64, it.scale, true));
        for (float[] m : monsters) list.add(new Sprite(m[0], m[1], S_MONSTER, 64, 1, false));
        final float fpx = px, fpy = py;
        Collections.sort(list, new Comparator<Sprite>() {
            public int compare(Sprite a, Sprite b) {
                float da = (a.x - fpx) * (a.x - fpx) + (a.y - fpy) * (a.y - fpy);
                float db = (b.x - fpx) * (b.x - fpx) + (b.y - fpy) * (b.y - fpy);
                return Float.compare(db, da);
            }
        });
        long now = System.currentTimeMillis();
        for (Sprite s : list) {
            float sx = s.x - px, sy = s.y - py;
            float tx = invDet * (dirY * sx - dirX * sy);
            float ty = invDet * (-planeY * sx + planeX * sy);
            if (ty < 0.15f) continue;
            int screenX = (int) (RW / 2f * (1 + tx / ty));
            int sh = Math.abs((int) (RH / ty * s.scale));
            int sw = sh;
            float bob = s.bob ? (float) Math.sin(now / 300.0 + s.x * 7) * 4 : 0;
            int sy0 = (int) ((RH - sh) / 2 + bob);
            int x0 = screenX - (sw >> 1), x1 = x0 + sw;
            float light = Math.max(0, 1.25f - ty / range) * lightF;
            if (light <= 0.02f) continue;
            for (int x = Math.max(0, x0); x < Math.min(RW, x1); x++) {
                if (ty >= zBuf[x]) continue;
                int texX = (x - x0) * s.size / sw;
                for (int y = Math.max(0, sy0); y < Math.min(RH, sy0 + sh); y++) {
                    int texY = (int) ((y - sy0 - bob) * s.size / sh);
                    if (texY < 0 || texY >= s.size) continue;
                    int c = s.spr[texY * s.size + texX];
                    if ((c >>> 24) == 0) continue;
                    buf[y * RW + x] = shade(c, light);
                }
            }
        }
        frame.setPixels(buf, 0, RW, 0, 0, RW, RH);
    }

    void Arrays_fill(int from, int to, int color) {
        java.util.Arrays.fill(buf, from, to, color);
    }

    float S(float v) {
        return v * getHeight() / 270f;
    }

    RectF pauseRect() {
        float s = getHeight() / 270f;
        return new RectF(S(8), S(8), S(40), S(34));
    }

    RectF flashRect() {
        float s = getHeight() / 270f;
        return new RectF(getWidth() - S(76), S(8), getWidth() - S(8), S(34));
    }

    void text(Canvas c, String t, float x, float y, float size, int color, boolean center) {
        tp.setTextSize(S(size));
        tp.setColor(color);
        tp.setTextAlign(center ? Paint.Align.CENTER : Paint.Align.LEFT);
        c.drawText(t, x, y, tp);
    }

    String[] wrap(String t, float size, float maxW) {
        tp.setTextSize(S(size));
        ArrayList<String> lines = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (String w : t.split(" ")) {
            String next = cur.length() == 0 ? w : cur + " " + w;
            if (tp.measureText(next) > S(maxW) && cur.length() > 0) {
                lines.add(cur.toString());
                cur = new StringBuilder(w);
            } else {
                cur = new StringBuilder(next);
            }
        }
        if (cur.length() > 0) lines.add(cur.toString());
        return lines.toArray(new String[0]);
    }

    void drawHud(Canvas c) {
        float w = getWidth(), h = getHeight();
        text(c, "KAT " + (levelIdx + 1) + ": " + names[levelIdx] + "   NOT " + notesFound + "/6",
                w / 2, S(22), 11, 0xFFcfc8b8, true);
        tp.setColor(0xFF333333);
        c.drawRect(S(8), h - S(20), S(68), h - S(10), tp);
        tp.setColor(battery > 30 ? 0xFF99ff99 : 0xFFFF6666);
        c.drawRect(S(8), h - S(20), S(8) + S(60) * battery / 100f, h - S(10), tp);
        text(c, "FENER " + battery + "%", S(74), h - S(11), 10, 0xFFcfc8b8, false);
        if (hasKey) text(c, "ANAHTAR ✓", S(8), h - S(28), 10, 0xFFFFD700, false);
        if (danger > 0) {
            tp.setColor(Color.argb((int) (danger * 45), 150, 0, 0));
            c.drawRect(0, 0, w, h, tp);
        }
        if (toastT > 0) {
            text(c, toast, w / 2, h - S(34), 11, 0xFFFFFFFF, true);
        }
    }

    void drawButtons(Canvas c) {
        if (state != ST_PLAYING && state != ST_PAUSE) return;
        tp.setStyle(Paint.Style.FILL);
        tp.setColor(0x88000000);
        c.drawRoundRect(pauseRect(), S(4), S(4), tp);
        c.drawRoundRect(flashRect(), S(4), S(4), tp);
        text(c, "II", pauseRect().centerX(), S(26), 12, 0xFFffffff, true);
        text(c, flashlight ? "FENER AÇIK" : "FENER KAPALI", flashRect().centerX(), S(26), 9, 0xFFffffff, true);
    }

    void dim(Canvas c, int alpha) {
        tp.setStyle(Paint.Style.FILL);
        tp.setColor(Color.argb(alpha, 0, 0, 0));
        c.drawRect(0, 0, getWidth(), getHeight(), tp);
    }

    void drawOverlays(Canvas c) {
        float w = getWidth(), h = getHeight();
        if (state == ST_TITLE) {
            dim(c, 190);
            text(c, "KARANLIK EV", w / 2, h * 0.22f, 30, 0xFFe8e0d0, true);
            String[] lines = {
                    "1998'de bu evde bir şey oldu. Yıllar sonra geri döndün.",
                    "Kardeşin Efe'nin izi bodrumda. Üç kat, altı not, bir anahtar",
                    "ve seni avlayan beyaz yüzlü bir şey..."
            };
            int i = 0;
            for (String l : lines) text(c, l, w / 2, h * 0.36f + i++ * S(16), 11, 0xFFb8b0a0, true);
            text(c, "BAŞLAK İÇİN EKRANA DOKUN", w / 2, h * 0.66f, 14, 0xFFFF5a5a, true);
            text(c, "Sol yarım: hareket çubuğu • Sağ yarım: bakış", w / 2, h * 0.80f, 9, 0xFF8a8478, true);
            text(c, "Sağ üst: fener • Sol üst: duraklat", w / 2, h * 0.86f, 9, 0xFF8a8478, true);
        } else if (state == ST_NOTE) {
            dim(c, 200);
            text(c, "NOT", w / 2, h * 0.25f, 22, 0xFFe8e0d0, true);
            String[] lines = wrap(currentNote, 12, 380);
            int i = 0;
            for (String l : lines) text(c, l, w / 2, h * 0.40f + i++ * S(18), 12, 0xFFd8d0c0, true);
            text(c, "Kapatmak için dokun", w / 2, h * 0.80f, 11, 0xFFFF5a5a, true);
        } else if (state == ST_PAUSE) {
            dim(c, 170);
            text(c, "DURAKLATILDI", w / 2, h * 0.45f, 22, 0xFFe8e0d0, true);
            text(c, "Devam için dokun", w / 2, h * 0.60f, 12, 0xFFFF5a5a, true);
        } else if (state == ST_DEAD) {
            dim(c, 200);
            text(c, "YAKALANDIN...", w / 2, h * 0.30f, 26, 0xFFFF3333, true);
            text(c, "TEKRAR DENE", w * 0.28f, h * 0.55f, 16, 0xFFe8e0d0, true);
            text(c, "MENÜ", w * 0.72f, h * 0.55f, 16, 0xFFe8e0d0, true);
            text(c, "Seçmek için dokun", w / 2, h * 0.72f, 10, 0xFF8a8478, true);
        } else if (state == ST_LEVELEND) {
            dim(c, 180);
            text(c, "KAT GEÇİLDİ", w / 2, h * 0.32f, 24, 0xFFe8e0d0, true);
            text(c, names[levelIdx] + " tamamlandı.", w / 2, h * 0.46f, 12, 0xFFb8b0a0, true);
            text(c, "Sıradaki: " + names[levelIdx + 1], w / 2, h * 0.56f, 12, 0xFFe8e0d0, true);
            text(c, "Devam için dokun", w / 2, h * 0.72f, 13, 0xFFFF5a5a, true);
        } else if (state == ST_WIN) {
            dim(c, 190);
            text(c, "SABAH OLDU", w / 2, h * 0.22f, 26, 0xFF99ff99, true);
            text(c, "Efe'yi kollarında taşıyarak evi terk ediyorsun.", w / 2, h * 0.36f, 12, 0xFFb8b0a0, true);
            text(c, "Arkanızda ev bir kez daha çöktü.", w / 2, h * 0.44f, 12, 0xFFb8b0a0, true);
            text(c, winStats, w / 2, h * 0.56f, 12, 0xFFe8e0d0, true);
            text(c, "Menü için dokun", w / 2, h * 0.72f, 12, 0xFFFF5a5a, true);
        }
    }

    void drawJumpscare(Canvas c) {
        c.drawColor(Color.BLACK);
        float sc = getHeight() * (1.1f + jumpT * 1.6f);
        float sh = R.nextFloat() * 40 - 20;
        c.drawBitmap(monsterBmp, null,
                new RectF(getWidth() / 2 - sc / 2 + sh, getHeight() / 2 - sc / 2 + sh,
                        getWidth() / 2 + sc / 2 + sh, getHeight() / 2 + sc / 2 + sh), bp);
        tp.setColor(Color.argb((int) Math.min(120, jumpT * 120), 120, 0, 0));
        c.drawRect(0, 0, getWidth(), getHeight(), tp);
    }

    protected void onDraw(Canvas c) {
        if (state == ST_JUMPSCARE) {
            drawJumpscare(c);
            return;
        }
        render();
        c.drawBitmap(frame, null, new Rect(0, 0, getWidth(), getHeight()), bp);
        if (state == ST_PLAYING || state == ST_PAUSE || state == ST_NOTE) drawHud(c);
        drawButtons(c);
        drawOverlays(c);
    }

    void handleTap(float x, float y) {
        if (state == ST_TITLE) startGame();
        else if (state == ST_NOTE || state == ST_PAUSE) state = ST_PLAYING;
        else if (state == ST_LEVELEND) { loadLevel(levelIdx + 1); state = ST_PLAYING; }
        else if (state == ST_WIN) state = ST_TITLE;
        else if (state == ST_DEAD) {
            if (x < getWidth() / 2) { loadLevel(levelIdx); state = ST_PLAYING; }
            else state = ST_TITLE;
        }
    }

    public boolean onTouchEvent(MotionEvent e) {
        int action = e.getActionMasked();
        int idx = e.getActionIndex();
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
            float x = e.getX(idx), y = e.getY(idx);
            if (state == ST_PLAYING || state == ST_PAUSE) {
                if (pauseRect().contains(x, y)) {
                    state = state == ST_PLAYING ? ST_PAUSE : ST_PLAYING;
                    return true;
                }
                if (state == ST_PLAYING && flashRect().contains(x, y)) {
                    if (battery > 0) flashlight = !flashlight;
                    return true;
                }
            }
            if (state != ST_PLAYING) {
                handleTap(x, y);
                return true;
            }
            if (x < getWidth() / 2 && joyId == -1) {
                joyId = e.getPointerId(idx);
                joyOX = x; joyOY = y; joyFX = 0; joyFY = 0;
            } else if (lookId == -1) {
                lookId = e.getPointerId(idx);
                lookLastX = x;
            }
        } else if (action == MotionEvent.ACTION_MOVE) {
            for (int i = 0; i < e.getPointerCount(); i++) {
                int id = e.getPointerId(i);
                float x = e.getX(i), y = e.getY(i);
                if (id == joyId) {
                    float dx = (x - joyOX) / 120f, dy = (joyOY - y) / 120f;
                    float m = (float) Math.hypot(dx, dy);
                    if (m > 1) { dx /= m; dy /= m; }
                    joyFX = dx; joyFY = dy;
                } else if (id == lookId) {
                    lookAccum += (x - lookLastX) * 0.006f;
                    lookLastX = x;
                }
            }
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP
                || action == MotionEvent.ACTION_CANCEL) {
            int id = e.getPointerId(idx);
            if (id == joyId) { joyId = -1; joyFX = 0; joyFY = 0; }
            if (id == lookId) lookId = -1;
        }
        return true;
    }

    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        running = true;
        thread = new Thread(() -> {
            long last = System.nanoTime();
            while (running) {
                long now = System.nanoTime();
                float dt = Math.min(0.05f, (now - last) / 1e9f);
                last = now;
                if (state == ST_PLAYING) update(dt);
                else if (state == ST_JUMPSCARE) {
                    jumpT += dt;
                    if (jumpT > 1.4f) state = ST_DEAD;
                }
                postInvalidateOnAnimation();
                try { Thread.sleep(16); } catch (InterruptedException e) { }
            }
        });
        thread.start();
    }

    protected void onDetachedFromWindow() {
        running = false;
        super.onDetachedFromWindow();
    }
}
