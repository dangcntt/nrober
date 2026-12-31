using System;
using Mod.Graphics;
using UnityEngine;

namespace Mod
{
    /// <summary>
    /// Passive, ADMIN_ONLY-gated cinematic VFX & HUD renderer for Divine Ascension 120B
    /// (Thien Su nclass 3: skills 27..35 | Than Huy Diet nclass 4: skills 36..44).
    /// Triggered strictly by server packets cmd 120 sub 9 / sub 10.
    /// Zero menu/button/hotkey UI exposed in standalone builds.
    /// </summary>
    internal sealed class DivineVfxManager
    {
        private static DivineVfxManager instance;

        internal static DivineVfxManager gI()
        {
            if (instance == null)
                instance = new DivineVfxManager();
            return instance;
        }

        // ---- Additive shader & 20 cached textures ----
        private static bool assetsLoaded;
        private static Material addMat;
        private static Texture2D texMandala;
        private static Texture2D texSupernova;
        private static Texture2D texVerdictHalo;
        private static Texture2D texSlash;
        private static Texture2D texUiAura;
        private static Texture2D texClock;
        private static Texture2D texSeal;
        private static Texture2D texTimeCage;
        private static Texture2D texGoldChains;

        private static Texture2D texHakaiSphere;
        private static Texture2D texHakaiExplosion;
        private static Texture2D texBlackHole;
        private static Texture2D texMeteor;
        private static Texture2D texGroundCrack;
        private static Texture2D texSpaceRift;
        private static Texture2D texMagmaPillar;
        private static Texture2D texClawSlash;
        private static Texture2D texEgoAura;
        private static Texture2D texHakaiSigil;
        private static Texture2D texHakaiVortex;

        // ---- Object pools (zero GC per frame) ----
        private const int MAX_EFFECTS = 48;
        private static int MaxParticles => Application.isMobilePlatform ? 180 : 260;

        private enum VfxKind : byte
        {
            None = 0,
            Slash = 1,          // 27
            HolySpear = 2,      // 28
            TimeStop = 3,       // 29
            TimeRewind = 4,     // 30
            SealChains = 5,     // 32
            MandalaOrbs = 6,    // 34
            VerdictPillar = 7,  // 35
            ClawFrenzy = 8,     // 36
            HakaiBarrage = 9,   // 37
            BlackHole = 10,     // 39
            MeteorRift = 11,    // 40
            SnapErase = 12,     // 41
            GalaxyOrb = 13,     // 43
            HakaiFinal = 14,    // 44
            TimeShatter = 15,   // 29 shatter (flags & 0x02)
            GhostDash = 16      // 27 / 36 ghost trail
        }

        private struct VfxSlot
        {
            public bool active;
            public VfxKind kind;
            public int casterId;
            public int targetId;
            public float startX, startY;
            public float targetX, targetY;
            public float age, duration;
            public short param1;
            public byte flags;
            public float angle;
            public float scale;
            public int step;
        }

        private struct Particle
        {
            public bool active;
            public float x, y, vx, vy;
            public float age, life, size;
            public byte kind; // 0=glow, 1=streak, 2=shard
            public Color color;
            public float gravity;
            public float floorY;
            public float rot, vrot;
        }

        private readonly VfxSlot[] effects = new VfxSlot[MAX_EFFECTS];
        private readonly Particle[] particles = new Particle[260];
        private int activeEffectCount;
        private int activeParticleCount;

        private float impactFlashTimer;
        private Color impactFlashColor = Color.white;
        private float globalTime;
        private float lastUpdateRealTime;

        // Cached HUD text (zero GC per frame)
        private int cachedUiTenths = -1;
        private string cachedUiText = string.Empty;
        private int cachedHakaiAlpha = -1;

        // Reusable GUI text style for H A K A I !
        private static GUIStyle hakaiStyle;
        private static GUIStyle hudLabelStyle;
        private static readonly GUIContent tmpContent = new GUIContent();
        private static Texture2D whiteTex;

        private static bool IsLowGraphic => GameCanvas.lowGraphic || GraphicsReducer.Level >= ReduceGraphicsLevel.Level1;

        internal static void EnsureAssets()
        {
            if (assetsLoaded)
                return;
            assetsLoaded = true;
            try
            {
                Shader sh = Resources.Load<Shader>("DivineVFX/DivineAdditive");
                if (sh == null)
                    sh = Shader.Find("Unlit/DivineAdditive");
                if (sh != null)
                    addMat = new Material(sh) { hideFlags = HideFlags.HideAndDontSave };
            }
            catch
            {
                addMat = null;
            }
            whiteTex = Texture2D.whiteTexture;

            texMandala        = Resources.Load<Texture2D>("DivineVFX/vfx_mandala");
            texSupernova      = Resources.Load<Texture2D>("DivineVFX/vfx_supernova");
            texVerdictHalo    = Resources.Load<Texture2D>("DivineVFX/vfx_verdictHalo");
            texSlash          = Resources.Load<Texture2D>("DivineVFX/vfx_slash");
            texUiAura         = Resources.Load<Texture2D>("DivineVFX/vfx_uiAura");
            texClock          = Resources.Load<Texture2D>("DivineVFX/vfx_clock");
            texSeal           = Resources.Load<Texture2D>("DivineVFX/vfx_seal");
            texTimeCage       = Resources.Load<Texture2D>("DivineVFX/vfx_timeCage");
            texGoldChains     = Resources.Load<Texture2D>("DivineVFX/vfx_goldChains");

            texHakaiSphere    = Resources.Load<Texture2D>("DivineVFX/vfx_hakaiSphere");
            texHakaiExplosion = Resources.Load<Texture2D>("DivineVFX/vfx_hakaiExplosion");
            texBlackHole      = Resources.Load<Texture2D>("DivineVFX/vfx_blackHole");
            texMeteor         = Resources.Load<Texture2D>("DivineVFX/vfx_meteor");
            texGroundCrack    = Resources.Load<Texture2D>("DivineVFX/vfx_groundCrack");
            texSpaceRift      = Resources.Load<Texture2D>("DivineVFX/vfx_spaceRift");
            texMagmaPillar    = Resources.Load<Texture2D>("DivineVFX/vfx_magmaPillar");
            texClawSlash      = Resources.Load<Texture2D>("DivineVFX/vfx_clawSlash");
            texEgoAura        = Resources.Load<Texture2D>("DivineVFX/vfx_egoAura");
            texHakaiSigil     = Resources.Load<Texture2D>("DivineVFX/vfx_hakaiSigil");
            texHakaiVortex    = Resources.Load<Texture2D>("DivineVFX/vfx_hakaiVortex");
        }

        internal void Clear()
        {
            for (int i = 0; i < MAX_EFFECTS; i++)
                effects[i].active = false;
            for (int i = 0; i < particles.Length; i++)
                particles[i].active = false;
            activeEffectCount = 0;
            activeParticleCount = 0;
            impactFlashTimer = 0f;
            cachedUiTenths = -1;
            cachedUiText = string.Empty;
            lastUpdateRealTime = Time.unscaledTime;
        }

        internal float GetTargetLiftOffset(int charId)
        {
            for (int i = 0; i < MAX_EFFECTS; i++)
            {
                ref VfxSlot s = ref effects[i];
                if (!s.active || s.kind != VfxKind.HakaiFinal || s.targetId != charId)
                    continue;
                float t = Mathf.Clamp01(s.age / Math.Max(0.01f, s.duration));
                if (t < 0.78f)
                {
                    float up = Mathf.Clamp01(t / 0.25f);
                    return -68f * EaseOutCubic(up);
                }
                float down = Mathf.Clamp01((t - 0.78f) / 0.22f);
                return -68f * (1f - down);
            }
            return 0f;
        }

        internal void Play(int casterId, short skillTemplateId, sbyte targetType, int targetId, short targetX, short targetY, short param1, byte flags)
        {
            EnsureAssets();
            float tx = targetX;
            float ty = targetY;
            float sx = tx;
            float sy = ty;

            Char caster = (Char.myCharz() != null && Char.myCharz().charID == casterId)
                ? Char.myCharz()
                : GameScr.findCharInMap(casterId);
            if (caster != null)
            {
                sx = caster.cx;
                sy = caster.cy;
            }
            if (targetType == 1 && targetId != -1)
            {
                Char tgt = (Char.myCharz() != null && Char.myCharz().charID == targetId)
                    ? Char.myCharz()
                    : GameScr.findCharInMap(targetId);
                if (tgt != null)
                {
                    tx = tgt.cx;
                    ty = tgt.cy;
                }
            }

            if (skillTemplateId == 29 && (flags & 0x02) != 0)
            {
                SpawnEffect(VfxKind.TimeShatter, casterId, targetId, sx, sy, tx, ty, 0.7f, param1, flags, 0f, 1f);
                SpawnBurst(tx, ty - 28f, 22, new Color(0.45f, 0.90f, 1.0f, 1f), 2, 180f, ty);
                return;
            }

            switch (skillTemplateId)
            {
                case 27: // Quyen Truong Tram
                    SpawnEffect(VfxKind.Slash, casterId, targetId, sx, sy, tx, ty, 0.65f, param1, flags, 0f, 1f);
                    SpawnEffect(VfxKind.GhostDash, casterId, targetId, sx, sy, tx, ty, 0.45f, 0, 0, 0f, 1f);
                    break;
                case 28: // Thanh Quang Chuong
                    SpawnEffect(VfxKind.HolySpear, casterId, targetId, sx, sy, tx, ty, 0.85f, param1, flags, 0f, 1f);
                    break;
                case 29: // Ngung Dong Thoi Gian
                    float tsDur = param1 > 0 ? Mathf.Clamp(param1 / 10f, 1.5f, 12f) : 4.0f;
                    SpawnEffect(VfxKind.TimeStop, casterId, targetId, sx, sy, tx, ty, tsDur, param1, flags, 0f, 1f);
                    break;
                case 30: // Dao Nguoc Thoi Gian
                    SpawnEffect(VfxKind.TimeRewind, casterId, targetId, sx, sy, sx, sy, 1.5f, param1, flags, 0f, 1f);
                    SpawnBurst(sx, sy - 20f, 18, new Color(0.32f, 0.95f, 0.86f, 1f), 0, 65f, sy, -70f);
                    break;
                case 31: // Ban Nang Tu Ve (aura persists from state flags & 0x02)
                    SpawnBurst(sx, sy - 24f, 16, new Color(0.75f, 0.92f, 1.0f, 1f), 0, 75f, sy, -60f);
                    break;
                case 32: // Vong Hao Quang Phong An
                    float sealDur = param1 > 0 ? Mathf.Clamp(param1 / 10f, 1.5f, 12f) : 5.0f;
                    SpawnEffect(VfxKind.SealChains, casterId, targetId, sx, sy, tx, ty, sealDur, param1, flags, 0f, 1f);
                    break;
                case 34: // Thap Nhi Vu Tru Tran
                    float mScale = param1 > 0 ? Mathf.Clamp(param1 / 100f, 0.85f, 1.9f) : 1.0f;
                    SpawnEffect(VfxKind.MandalaOrbs, casterId, targetId, sx, sy, tx, ty, 2.0f, param1, flags, 0f, mScale);
                    break;
                case 35: // Thien Phat Dai Thien Su
                    SpawnEffect(VfxKind.VerdictPillar, casterId, targetId, sx, sy, tx, ty, 1.85f, param1, flags, 0f, 1f);
                    break;
                case 36: // Loan Vu Ma Trao
                    SpawnEffect(VfxKind.ClawFrenzy, casterId, targetId, sx, sy, tx, ty, 1.15f, param1, flags, 0f, 1f);
                    SpawnEffect(VfxKind.GhostDash, casterId, targetId, sx, sy, tx, ty, 0.65f, 0, 1, 0f, 1f);
                    break;
                case 37: // Lien Hoan Dan Hakai
                    SpawnEffect(VfxKind.HakaiBarrage, casterId, targetId, sx, sy, tx, ty, 1.35f, param1, flags, 0f, 1f);
                    break;
                case 38: // Bao No Than Huy Diet (aura persists from state flags & 0x10)
                    SpawnBurst(sx, sy - 20f, 20, new Color(0.85f, 0.25f, 1.0f, 1f), 1, 130f, sy, -90f);
                    break;
                case 39: // Ho Den Trong Luc
                    float bhDur = param1 > 0 ? Mathf.Clamp(param1 / 10f, 1.8f, 10f) : 4.2f;
                    SpawnEffect(VfxKind.BlackHole, casterId, targetId, sx, sy, tx, ty, bhDur, param1, flags, 0f, 1f);
                    break;
                case 40: // Mua Thien Thach Diet The
                    SpawnEffect(VfxKind.MeteorRift, casterId, targetId, sx, sy, tx, ty, 2.6f, param1, flags, 0f, 1f);
                    break;
                case 41: // Bung Tay Xoa So
                    SpawnEffect(VfxKind.SnapErase, casterId, targetId, sx, sy, tx, ty, 1.05f, param1, flags, 0f, 1f);
                    if (!IsLowGraphic)
                    {
                        impactFlashTimer = 0.11f;
                        impactFlashColor = new Color(1f, 0.86f, 0.96f, 0.82f);
                    }
                    break;
                case 43: // Thien Ha Huy Diet Cau
                    SpawnEffect(VfxKind.GalaxyOrb, casterId, targetId, sx, sy, tx, ty, 2.15f, param1, flags, 0f, (flags & 0x01) != 0 ? 1.35f : 1.0f);
                    break;
                case 44: // Hakai Tuyet Diet
                    SpawnEffect(VfxKind.HakaiFinal, casterId, targetId, sx, sy, tx, ty, 2.65f, param1, flags, 0f, (flags & 0x01) != 0 ? 1.25f : 1.0f);
                    SpawnBurst(tx, ty - 24f, IsLowGraphic ? 28 : 110, new Color(0.86f, 0.30f, 1.0f, 1f), 0, 55f, ty, -135f);
                    break;
            }
        }

        private void SpawnEffect(VfxKind kind, int casterId, int targetId, float sx, float sy, float tx, float ty, float duration, short param1, byte flags, float angle, float scale)
        {
            int idx = -1;
            float oldest = -1f;
            int oldestIdx = 0;
            for (int i = 0; i < MAX_EFFECTS; i++)
            {
                if (!effects[i].active)
                {
                    idx = i;
                    break;
                }
                if (effects[i].age > oldest)
                {
                    oldest = effects[i].age;
                    oldestIdx = i;
                }
            }
            if (idx == -1)
                idx = oldestIdx;
            else
                activeEffectCount++;

            effects[idx] = new VfxSlot
            {
                active = true,
                kind = kind,
                casterId = casterId,
                targetId = targetId,
                startX = sx,
                startY = sy,
                targetX = tx,
                targetY = ty,
                age = 0f,
                duration = duration,
                param1 = param1,
                flags = flags,
                angle = angle,
                scale = scale,
                step = 0
            };
        }

        private void SpawnParticle(float x, float y, float vx, float vy, float life, float size, byte kind, Color col, float gravity, float floorY, float vrot = 0f)
        {
            int maxP = MaxParticles;
            if (activeParticleCount >= maxP)
                return;
            for (int i = 0; i < maxP; i++)
            {
                if (!particles[i].active)
                {
                    particles[i] = new Particle
                    {
                        active = true,
                        x = x, y = y,
                        vx = vx, vy = vy,
                        age = 0f, life = life,
                        size = size, kind = kind,
                        color = col,
                        gravity = gravity,
                        floorY = floorY,
                        rot = UnityEngine.Random.Range(0f, 360f),
                        vrot = vrot
                    };
                    activeParticleCount++;
                    return;
                }
            }
        }

        private void SpawnBurst(float cx, float cy, int count, Color col, byte kind, float speed, float floorY, float upBias = 0f)
        {
            if (IsLowGraphic)
                count = Math.Max(4, count / 3);
            for (int i = 0; i < count; i++)
            {
                float a = UnityEngine.Random.Range(0f, Mathf.PI * 2f);
                float sp = UnityEngine.Random.Range(speed * 0.35f, speed);
                float vx = Mathf.Cos(a) * sp;
                float vy = Mathf.Sin(a) * sp * 0.7f + upBias;
                float grav = (kind == 2) ? 380f : ((upBias < 0f) ? -35f : 40f);
                float sz = (kind == 2) ? UnityEngine.Random.Range(3f, 7f) : UnityEngine.Random.Range(3f, 8f);
                SpawnParticle(cx, cy, vx, vy, UnityEngine.Random.Range(0.35f, 1.15f), sz, kind, col, grav, floorY, UnityEngine.Random.Range(-360f, 360f));
            }
        }

        internal void Update()
        {
            float now = Time.unscaledTime;
            float dt = now - lastUpdateRealTime;
            lastUpdateRealTime = now;
            if (dt <= 0f || dt > 0.1f)
                dt = 0.033f;
            globalTime += dt;

            if (impactFlashTimer > 0f)
                impactFlashTimer = Math.Max(0f, impactFlashTimer - dt);

#if UNITY_EDITOR
            // Mock triggers strictly for Editor visual verification (stripped from ALL standalone builds)
            if (Input.GetKeyDown(KeyCode.F9))
                EditorTriggerMock(1);
            else if (Input.GetKeyDown(KeyCode.F10))
                EditorTriggerMock(2);
#endif

            if (activeEffectCount > 0)
            {
                for (int i = 0; i < MAX_EFFECTS; i++)
                {
                    if (!effects[i].active)
                        continue;
                    ref VfxSlot s = ref effects[i];
                    s.age += dt;
                    if (s.kind == VfxKind.BlackHole && !IsLowGraphic && UnityEngine.Random.value < 0.65f)
                    {
                        float a = UnityEngine.Random.Range(0f, Mathf.PI * 2f);
                        float r = UnityEngine.Random.Range(55f, 120f);
                        float px = s.targetX + Mathf.Cos(a) * r;
                        float py = (s.targetY - 40f) + Mathf.Sin(a) * r * 0.6f;
                        SpawnParticle(px, py, (s.targetX - px) * 2.2f, ((s.targetY - 40f) - py) * 2.2f, 0.42f, 4f, 1, new Color(0.75f, 0.3f, 1f, 0.9f), 0f, s.targetY);
                    }
                    else if (s.kind == VfxKind.ClawFrenzy && s.step == 0 && s.age >= s.duration * 0.72f)
                    {
                        s.step = 1;
                        SpawnBurst(s.targetX, s.targetY - 12f, 18, new Color(0.9f, 0.35f, 1f, 1f), 2, 165f, s.targetY);
                    }
                    else if (s.kind == VfxKind.BlackHole && s.step == 0 && s.age >= s.duration * 0.85f)
                    {
                        s.step = 1;
                        SpawnBurst(s.targetX, s.targetY - 22f, 22, new Color(0.88f, 0.25f, 1f, 1f), 2, 185f, s.targetY);
                    }
                    if (s.age >= s.duration)
                    {
                        s.active = false;
                        activeEffectCount--;
                    }
                }
            }

            if (activeParticleCount > 0)
            {
                int maxP = particles.Length;
                for (int i = 0; i < maxP; i++)
                {
                    if (!particles[i].active)
                        continue;
                    ref Particle p = ref particles[i];
                    p.age += dt;
                    if (p.age >= p.life)
                    {
                        p.active = false;
                        activeParticleCount--;
                        continue;
                    }
                    p.vy += p.gravity * dt;
                    p.x += p.vx * dt;
                    p.y += p.vy * dt;
                    p.rot += p.vrot * dt;
                    if (p.kind == 2 && p.y > p.floorY)
                    {
                        p.y = p.floorY;
                        p.vy *= -0.45f;
                        p.vx *= 0.72f;
                    }
                }
            }
        }

#if UNITY_EDITOR
        private int editorMockStep;
        private void EditorTriggerMock(int path)
        {
            Char me = Char.myCharz();
            if (me == null) return;
            me.divinePath = (sbyte)path;
            me.divineForm = (sbyte)(editorMockStep % 3);
            me.divineFlags = (byte)(0x01 | (path == 1 ? 0x02 : 0x10));
            me.divineUiChargeSec = (path == 1) ? 8.5f : 0f;
            short[] ts = { 27, 28, 29, 30, 31, 32, 34, 35 };
            short[] hd = { 36, 37, 38, 39, 40, 41, 43, 44 };
            short sid = (path == 1) ? ts[editorMockStep % ts.Length] : hd[editorMockStep % hd.Length];
            editorMockStep++;
            Play(me.charID, sid, 0, -1, (short)(me.cx + me.cdir * 130), (short)me.cy, 150, 0x01);
        }
#endif

        // ---- Rendering entry points called from GameScr.paint(g) ----

        internal void PaintBehindEntities(mGraphics g)
        {
            if (activeEffectCount == 0 && !HasAnyPersistentDivineAura())
                return;
            if (Event.current == null || Event.current.type != EventType.Repaint)
                return;
            EnsureAssets();

            float z = mGraphics.zoomLevel;
            float ox = g.translateX;
            float oy = g.translateY;

            // Persistent behind-entity auras (31 UI / 38 Ego)
            PaintPersistentAurasBehind(ox, oy, z);

            for (int i = 0; i < MAX_EFFECTS; i++)
            {
                if (!effects[i].active)
                    continue;
                ref VfxSlot s = ref effects[i];
                float t = Mathf.Clamp01(s.age / Math.Max(0.01f, s.duration));
                float sx = s.targetX * z + ox;
                float sy = s.targetY * z + oy;
                float cx = s.startX * z + ox;
                float cy = s.startY * z + oy;

                switch (s.kind)
                {
                    case VfxKind.TimeStop:
                        // NO pentagon! 3D perspective floor clock behind Boss
                        float ca = Mathf.Clamp01(t < 0.1f ? t / 0.1f : (t > 0.85f ? (1f - t) / 0.15f : 1f));
                        DrawAdd(texClock, sx, sy, 148f * z, 52f * z, globalTime * 35f, new Color(0.35f, 0.88f, 1f, 0.82f * ca));
                        DrawAdd(texClock, sx, sy - 30f * z, 112f * z, 112f * z, -globalTime * 18f, new Color(0.28f, 0.72f, 1f, 0.35f * ca));
                        break;

                    case VfxKind.TimeRewind:
                        float ra = Mathf.Sin(t * Mathf.PI);
                        DrawAdd(texClock, cx, cy - 22f * z, 124f * z, 124f * z, -globalTime * 140f, new Color(0.32f, 0.96f, 0.86f, 0.8f * ra));
                        DrawAdd(texSeal, cx, cy, 130f * z, 42f * z, globalTime * 120f, new Color(0.55f, 1f, 0.92f, 0.75f * ra));
                        break;

                    case VfxKind.SealChains:
                        // NO X-cross bars! 3D floor seal behind Boss + single thin tilted gold ring
                        float sa = Mathf.Clamp01(t < 0.12f ? t / 0.12f : (t > 0.88f ? (1f - t) / 0.12f : 1f));
                        DrawAdd(texSeal, sx, sy, 138f * z, 48f * z, globalTime * 55f, new Color(1f, 0.85f, 0.30f, 0.9f * sa));
                        break;

                    case VfxKind.MandalaOrbs:
                        float ma = Mathf.Clamp01(t < 0.15f ? t / 0.15f : (t > 0.85f ? (1f - t) / 0.15f : 1f));
                        float mSz = (165f + 25f * Mathf.Sin(t * Mathf.PI)) * s.scale * z;
                        DrawAdd(texMandala, cx, cy - 58f * z, mSz, mSz, globalTime * 42f, new Color(0.65f, 0.92f, 1f, 0.92f * ma));
                        break;

                    case VfxKind.VerdictPillar:
                        float va = Mathf.Sin(Mathf.Clamp01(t) * Mathf.PI);
                        DrawAdd(texVerdictHalo, sx, sy - 165f * z, 190f * z, 72f * z, globalTime * 65f, new Color(1f, 0.92f, 0.52f, 0.95f * va));
                        DrawAdd(texSeal, sx, sy, 168f * z, 54f * z, -globalTime * 45f, new Color(1f, 0.86f, 0.35f, 0.9f * va));
                        break;

                    case VfxKind.ClawFrenzy:
                        if (t > 0.65f)
                        {
                            float ga = Mathf.Clamp01((1f - t) / 0.35f);
                            DrawAdd(texGroundCrack, sx, sy, 145f * z, 48f * z, 0f, new Color(0.9f, 0.38f, 1f, 0.95f * ga));
                        }
                        break;

                    case VfxKind.MeteorRift:
                        // NO top horizontal purple bar! Space Rift in sky strictly BEHIND entities
                        float openT = Mathf.Clamp01(t / 0.2f);
                        float closeT = t > 0.82f ? Mathf.Clamp01((1f - t) / 0.18f) : 1f;
                        float riftScale = EaseOutBack(openT) * closeT;
                        float rx = (s.startX * 0.35f + s.targetX * 0.65f) * z + ox;
                        float ry = (s.targetY - 155f) * z + oy;
                        DrawAdd(texSpaceRift, rx, ry, 230f * riftScale * z, 92f * riftScale * z, -12f, new Color(0.88f, 0.36f, 1f, 0.95f * closeT));
                        if (t > 0.28f)
                        {
                            float ca40 = Mathf.Clamp01(t > 0.8f ? (1f - t) / 0.2f : (t - 0.28f) / 0.2f);
                            DrawAdd(texGroundCrack, sx, sy, 195f * z, 60f * z, 0f, new Color(1f, 0.32f, 0.85f, 0.85f * ca40));
                        }
                        break;

                    case VfxKind.GalaxyOrb:
                        if (t > 0.2f)
                        {
                            float gca = Mathf.Clamp01(t > 0.88f ? (1f - t) / 0.12f : (t - 0.2f) / 0.2f);
                            DrawAdd(texGroundCrack, sx, sy, 190f * s.scale * z, 58f * s.scale * z, 0f, new Color(0.95f, 0.32f, 1f, 0.9f * gca));
                        }
                        break;

                    case VfxKind.HakaiFinal:
                        // Vertical space rift behind Boss
                        float hOpen = EaseOutBack(Mathf.Clamp01(t / 0.18f));
                        float hFade = t > 0.85f ? Mathf.Clamp01((1f - t) / 0.15f) : 1f;
                        float lift = GetTargetLiftOffset(s.targetId) * z;
                        DrawAdd(texSpaceRift, sx, sy - 38f * z + lift * 0.5f, 118f * hOpen * z, 210f * hOpen * z, 90f, new Color(0.92f, 0.28f, 1f, 0.95f * hFade));
                        DrawAdd(texHakaiVortex, sx, sy - 32f * z + lift, 155f * s.scale * z, 155f * s.scale * z, -globalTime * 150f, new Color(0.85f, 0.35f, 1f, 0.65f * hFade));
                        break;
                }
            }
        }

        internal void PaintFrontEffects(mGraphics g)
        {
            if (activeEffectCount == 0 && activeParticleCount == 0 && impactFlashTimer <= 0f)
                return;
            if (Event.current == null || Event.current.type != EventType.Repaint)
                return;
            EnsureAssets();

            float z = mGraphics.zoomLevel;
            float ox = g.translateX;
            float oy = g.translateY;

            // Impact flash (41 Snap Erase, skipped in lowGraphic)
            if (impactFlashTimer > 0f && !IsLowGraphic)
            {
                float ia = impactFlashTimer / 0.11f;
                Color c = impactFlashColor;
                c.a *= ia;
                GUI.color = c;
                GUI.DrawTexture(new Rect(0, 0, Screen.width, Screen.height), whiteTex);
                GUI.color = Color.white;
            }

            for (int i = 0; i < MAX_EFFECTS; i++)
            {
                if (!effects[i].active)
                    continue;
                ref VfxSlot s = ref effects[i];
                float t = Mathf.Clamp01(s.age / Math.Max(0.01f, s.duration));
                float sx = s.targetX * z + ox;
                float sy = s.targetY * z + oy;
                float cx = s.startX * z + ox;
                float cy = s.startY * z + oy;

                switch (s.kind)
                {
                    case VfxKind.Slash: // 27: 4 rotated slashes
                        for (int k = 0; k < 4; k++)
                        {
                            float lt = (t - k * 0.14f) / 0.35f;
                            if (lt < 0f || lt > 1f) continue;
                            float a = Mathf.Sin(lt * Mathf.PI);
                            float ang = -35f + k * 42f;
                            DrawAdd(texSlash, sx + ((k % 2 == 0) ? -8f : 8f) * z, sy - 24f * z, (110f + lt * 45f) * z, 44f * z, ang, new Color(0.55f, 0.90f, 1f, a));
                        }
                        break;

                    case VfxKind.GhostDash:
                        float ga = Mathf.Sin(t * Mathf.PI) * 0.48f;
                        Color gc = s.param1 == 1 ? new Color(0.85f, 0.28f, 1f, ga) : new Color(0.35f, 0.85f, 1f, ga);
                        for (int k = 1; k <= 3; k++)
                        {
                            float f = k / 4f;
                            float gx = Mathf.Lerp(cx, sx, f);
                            float gy = Mathf.Lerp(cy, sy, f) - 24f * z;
                            DrawAdd(s.param1 == 1 ? texEgoAura : texUiAura, gx, gy, 38f * z, 52f * z, 0f, gc);
                        }
                        break;

                    case VfxKind.HolySpear: // 28
                        if (t < 0.25f)
                        {
                            DrawAdd(texSeal, cx, cy - 24f * z, 56f * z, 56f * z, globalTime * 190f, new Color(0.55f, 0.92f, 1f, 0.95f));
                        }
                        else if (t < 0.65f)
                        {
                            float pt = (t - 0.25f) / 0.4f;
                            float bx = Mathf.Lerp(cx, sx, pt);
                            float by = Mathf.Lerp(cy - 24f * z, sy - 24f * z, pt);
                            float ang = Mathf.Atan2(sy - cy, sx - cx) * Mathf.Rad2Deg;
                            DrawAdd(texSlash, bx, by, 130f * z, 36f * z, ang, new Color(0.95f, 0.95f, 0.45f, 0.95f));
                            DrawAdd(texSupernova, bx, by, 44f * z, 44f * z, globalTime * 220f, new Color(0.45f, 0.92f, 1f, 0.9f));
                        }
                        else
                        {
                            float et = (t - 0.65f) / 0.35f;
                            DrawAdd(texSupernova, sx, sy - 24f * z, (90f + et * 110f) * z, (90f + et * 110f) * z, globalTime * 90f, new Color(1f, 0.95f, 0.65f, 1f - et));
                        }
                        break;

                    case VfxKind.TimeStop: // 29: vfx_timeCage snap-in 0.18s (NO pentagon!)
                        float snap = EaseOutBack(Mathf.Clamp01(s.age / 0.18f));
                        float ta = t > 0.88f ? (1f - t) / 0.12f : 1f;
                        DrawAdd(texTimeCage, sx, sy - 30f * z, 96f * (1.28f - 0.28f * snap) * z, 114f * (1.28f - 0.28f * snap) * z, 0f, new Color(0.55f, 0.94f, 1f, 0.92f * ta));
                        break;

                    case VfxKind.TimeShatter:
                        DrawAdd(texSupernova, sx, sy - 28f * z, (85f + t * 140f) * z, (85f + t * 140f) * z, t * 80f, new Color(0.55f, 0.95f, 1f, 1f - t));
                        break;

                    case VfxKind.SealChains: // 32: tighten 1.35x -> 1.0x (NO 4 X-cross bars!)
                        float tight = Mathf.Lerp(1.35f, 1.0f, EaseOutCubic(Mathf.Clamp01(s.age / 0.35f)));
                        float sca = t > 0.88f ? (1f - t) / 0.12f : 1f;
                        DrawAdd(texGoldChains, sx, sy - 28f * z, 108f * tight * z, 94f * tight * z, Mathf.Sin(globalTime * 2f) * 5f, new Color(1f, 0.88f, 0.35f, 0.95f * sca));
                        DrawAdd(texSeal, sx, sy - 26f * z, 102f * tight * z, 26f * tight * z, -12f, new Color(1f, 0.92f, 0.45f, 0.45f * sca));
                        break;

                    case VfxKind.MandalaOrbs: // 34: 12 Bezier ringed orbs -> supernova
                        for (int k = 0; k < 12; k++)
                        {
                            float delay = k * 0.055f;
                            float ot = (t - delay) / 0.55f;
                            if (ot < 0f || ot > 1f) continue;
                            float baseA = k * (Mathf.PI * 2f / 12f);
                            float p0x = cx + Mathf.Cos(baseA) * 68f * s.scale * z;
                            float p0y = (cy - 58f * z) + Mathf.Sin(baseA) * 52f * s.scale * z;
                            float p1x = (p0x + sx) * 0.5f + Mathf.Cos(baseA) * 45f * z;
                            float p1y = Mathf.Min(p0y, sy) - 55f * z;
                            float bx = QuadBezier(p0x, p1x, sx, ot);
                            float by = QuadBezier(p0y, p1y, sy - 24f * z, ot);
                            DrawAdd(texSupernova, bx, by, 26f * s.scale * z, 26f * s.scale * z, globalTime * 180f + k * 30f, new Color(0.55f, 0.92f, 1f, 0.95f));
                        }
                        if (t > 0.58f)
                        {
                            float et = (t - 0.58f) / 0.42f;
                            DrawAdd(texSupernova, sx, sy - 28f * z, (110f + et * 165f) * s.scale * z, (110f + et * 165f) * s.scale * z, globalTime * 60f, new Color(0.85f, 0.95f, 1f, 1f - et));
                        }
                        break;

                    case VfxKind.VerdictPillar: // 35: 5-layer light pillar + supernova
                        float beamT = Mathf.Clamp01((t - 0.12f) / 0.25f);
                        float fadeT = t > 0.72f ? Mathf.Clamp01((1f - t) / 0.28f) : 1f;
                        if (t > 0.12f)
                        {
                            for (int L = 0; L < 5; L++)
                            {
                                float w = (28f + L * 20f) * beamT * z;
                                Color bc = (L < 2) ? new Color(1f, 1f, 0.92f, 0.85f * fadeT) : new Color(1f, 0.82f, 0.28f, 0.34f * fadeT);
                                DrawAdd(whiteTex, sx, sy - 110f * z, w, 240f * z, 0f, bc);
                            }
                            DrawAdd(texSupernova, sx, sy - 12f * z, 175f * beamT * z, 175f * beamT * z, globalTime * 95f, new Color(1f, 0.94f, 0.62f, fadeT));
                        }
                        break;

                    case VfxKind.ClawFrenzy: // 36: 5-angle claw slashes + final magma pillar
                        for (int k = 0; k < 5; k++)
                        {
                            float lt = (t - k * 0.12f) / 0.25f;
                            if (lt < 0f || lt > 1f) continue;
                            float ang = -55f + k * 34f;
                            float offX = ((k % 2 == 0) ? -14f : 14f) * z;
                            DrawAdd(texClawSlash, sx + offX, sy - 26f * z, 118f * z, 52f * z, ang, new Color(0.95f, 0.28f, 1f, Mathf.Sin(lt * Mathf.PI)));
                        }
                        if (t > 0.68f)
                        {
                            float pt = (t - 0.68f) / 0.32f;
                            DrawAdd(texMagmaPillar, sx, sy - 75f * z, 96f * z, 185f * z, 0f, new Color(0.95f, 0.32f, 1f, 1f - pt));
                        }
                        break;

                    case VfxKind.HakaiBarrage: // 37: 6 curved Bezier hakai spheres
                        for (int k = 0; k < 6; k++)
                        {
                            float delay = k * 0.09f;
                            float ot = (t - delay) / 0.55f;
                            if (ot < 0f || ot > 1f) continue;
                            float arc = (k % 2 == 0 ? -1f : 1f) * (35f + (k / 2) * 24f) * z;
                            float p1x = (cx + sx) * 0.5f;
                            float p1y = (cy + sy) * 0.5f - 28f * z + arc;
                            float bx = QuadBezier(cx, p1x, sx, ot);
                            float by = QuadBezier(cy - 24f * z, p1y, sy - 24f * z, ot);
                            DrawAdd(texHakaiSphere, bx, by, 38f * z, 38f * z, globalTime * 220f + k * 60f, new Color(1f, 0.45f, 1f, 0.98f));
                            if (ot > 0.85f)
                                DrawAdd(texHakaiExplosion, sx, sy - 24f * z, 92f * z, 92f * z, globalTime * 90f, new Color(1f, 0.5f, 0.95f, 1f - (ot - 0.85f) / 0.15f));
                        }
                        break;

                    case VfxKind.BlackHole: // 39
                        float bScale = EaseOutBack(Mathf.Clamp01(s.age / 0.3f)) * (t > 0.88f ? (1f - t) / 0.12f : 1f);
                        DrawAdd(texBlackHole, sx, sy - 42f * z, 128f * bScale * z, 128f * bScale * z, globalTime * 110f, new Color(0.88f, 0.32f, 1f, 0.98f));
                        if (t > 0.82f)
                        {
                            float pt = (t - 0.82f) / 0.18f;
                            DrawAdd(texMagmaPillar, sx, sy - 85f * z, 118f * z, 210f * z, 0f, new Color(1f, 0.4f, 1f, 1f - pt));
                        }
                        break;

                    case VfxKind.MeteorRift: // 40: 10 meteors emerging from rift (0.22x -> 1.38x)
                        float rrx = (s.startX * 0.35f + s.targetX * 0.65f) * z + ox;
                        float rry = (s.targetY - 155f) * z + oy;
                        for (int k = 0; k < 10; k++)
                        {
                            float delay = 0.12f + k * 0.14f;
                            float mt = (s.age - delay) / 0.58f;
                            if (mt < 0f || mt > 1.3f) continue;
                            float landX = sx + ((k - 4.5f) * 26f) * z;
                            if (mt <= 1f)
                            {
                                float mx = Mathf.Lerp(rrx + ((k % 3) - 1) * 32f * z, landX, mt);
                                float my = Mathf.Lerp(rry, sy, mt * mt);
                                float ms = Mathf.Lerp(0.22f, 1.38f, mt);
                                float ang = Mathf.Atan2(sy - rry, landX - rrx) * Mathf.Rad2Deg;
                                DrawAdd(texMeteor, mx, my, 52f * ms * z, 52f * ms * z, ang, new Color(1f, 0.58f, 0.35f, 0.98f));
                            }
                            else
                            {
                                float et = (mt - 1f) / 0.3f;
                                DrawAdd(texHakaiExplosion, landX, sy - 10f * z, 108f * z, 108f * z, k * 45f, new Color(1f, 0.42f, 0.85f, 1f - et));
                                DrawAdd(texMagmaPillar, landX, sy - 60f * z, 58f * z, 145f * z, 0f, new Color(1f, 0.32f, 0.95f, (1f - et) * 0.8f));
                            }
                        }
                        break;

                    case VfxKind.SnapErase: // 41: magmaPillar rotated 90° horizontal
                        float sp = Mathf.Clamp01(t / 0.25f);
                        float sf = t > 0.35f ? Mathf.Clamp01((1f - t) / 0.65f) : 1f;
                        DrawAdd(texMagmaPillar, (cx + sx) * 0.5f, sy - 26f * z, 92f * sp * z, 260f * sp * z, 90f, new Color(1f, 0.35f, 0.96f, sf));
                        DrawAdd(texHakaiExplosion, sx, sy - 26f * z, (125f + t * 110f) * z, (125f + t * 110f) * z, globalTime * 90f, new Color(1f, 0.62f, 1f, sf));
                        break;

                    case VfxKind.GalaxyOrb: // 43: giant sphere + 0.35s clash + pillar/explosion
                        if (t < 0.62f)
                        {
                            float ct = t / 0.62f;
                            float gy = Mathf.Lerp(cy - 105f * z, sy - 38f * z, Mathf.Clamp01((ct - 0.35f) / 0.65f));
                            float gx = Mathf.Lerp(cx, sx, Mathf.Clamp01((ct - 0.35f) / 0.65f));
                            float gs = Mathf.Lerp(0.45f, 1.45f, Mathf.Clamp01(ct / 0.5f)) * s.scale;
                            DrawAdd(texHakaiSphere, gx, gy, 118f * gs * z, 118f * gs * z, globalTime * 165f, new Color(1f, 0.38f, 1f, 0.98f));
                        }
                        else
                        {
                            float et = (t - 0.62f) / 0.38f;
                            DrawAdd(texMagmaPillar, sx, sy - 92f * z, 152f * s.scale * z, 240f * s.scale * z, 0f, new Color(1f, 0.30f, 0.95f, 1f - et));
                            DrawAdd(texHakaiExplosion, sx, sy - 28f * z, (145f + et * 170f) * s.scale * z, (145f + et * 170f) * s.scale * z, globalTime * 75f, new Color(1f, 0.58f, 1f, 1f - et));
                        }
                        break;

                    case VfxKind.HakaiFinal: // 44: 2 sigils lifting Boss + glowing "H A K A I !"
                        float hf = t > 0.85f ? Mathf.Clamp01((1f - t) / 0.15f) : 1f;
                        float lift = GetTargetLiftOffset(s.targetId) * z;
                        DrawAdd(texHakaiSigil, sx, sy - 76f * z + lift, 128f * s.scale * z, 42f * z, globalTime * 95f, new Color(1f, 0.82f, 0.25f, 0.96f * hf));
                        DrawAdd(texHakaiSigil, sx, sy + 6f * z + lift * 0.45f, 128f * s.scale * z, 42f * z, -globalTime * 95f, new Color(0.95f, 0.32f, 1f, 0.96f * hf));
                        if (t > 0.18f && t < 0.88f)
                            DrawHakaiTitle(sx, sy - 115f * z + lift * 0.7f, z, hf);
                        break;
                }
            }

            // Pooled particles
            if (activeParticleCount > 0)
            {
                for (int i = 0; i < particles.Length; i++)
                {
                    if (!particles[i].active)
                        continue;
                    ref Particle p = ref particles[i];
                    float a = 1f - (p.age / p.life);
                    Color c = p.color;
                    c.a *= a;
                    float px = p.x * z + ox;
                    float py = p.y * z + oy;
                    if (p.kind == 1)
                    {
                        float ang = Mathf.Atan2(p.vy, p.vx) * Mathf.Rad2Deg;
                        DrawAdd(whiteTex, px, py, p.size * 3.8f * z, p.size * 0.6f * z, ang, c);
                    }
                    else if (p.kind == 2)
                    {
                        DrawAdd(whiteTex, px, py, p.size * z, p.size * 0.55f * z, p.rot, c);
                    }
                    else
                    {
                        DrawAdd(texSupernova != null ? texSupernova : whiteTex, px, py, p.size * 2.2f * z, p.size * 2.2f * z, 0f, c);
                    }
                }
            }
        }

        private bool HasAnyPersistentDivineAura()
        {
            Char me = Char.myCharz();
            if (me != null && (me.divineFlags & (0x02 | 0x10)) != 0)
                return true;
            if (GameScr.vCharInMap != null)
            {
                for (int i = 0; i < GameScr.vCharInMap.size(); i++)
                {
                    Char c = GameScr.vCharInMap.elementAt(i) as Char;
                    if (c != null && (c.divineFlags & (0x02 | 0x10)) != 0)
                        return true;
                }
            }
            return false;
        }

        private void PaintPersistentAurasBehind(float ox, float oy, float z)
        {
            Char me = Char.myCharz();
            if (me != null)
                PaintSinglePersistentAura(me, ox, oy, z);
            if (GameScr.vCharInMap != null)
            {
                for (int i = 0; i < GameScr.vCharInMap.size(); i++)
                {
                    Char c = GameScr.vCharInMap.elementAt(i) as Char;
                    if (c != null)
                        PaintSinglePersistentAura(c, ox, oy, z);
                }
            }
        }

        private void PaintSinglePersistentAura(Char c, float ox, float oy, float z)
        {
            float sx = c.cx * z + ox;
            float sy = c.cy * z + oy;
            float pulse = 0.85f + 0.15f * Mathf.Sin(globalTime * 5.2f);
            if (c.divinePath == 1 && (c.divineFlags & 0x02) != 0)
            {
                DrawAdd(texUiAura, sx, sy - 26f * z, 72f * pulse * z, 96f * pulse * z, 0f, new Color(0.68f, 0.90f, 1f, 0.72f));
            }
            else if (c.divinePath == 2 && (c.divineFlags & 0x10) != 0)
            {
                DrawAdd(texEgoAura, sx, sy - 26f * z, 78f * pulse * z, 102f * pulse * z, 0f, new Color(0.92f, 0.28f, 1f, 0.78f));
                DrawAdd(texGroundCrack, sx, sy, 92f * z, 28f * z, 0f, new Color(0.88f, 0.22f, 1f, 0.45f * pulse));
            }
        }

        // ---- Screen-space HUD: ONLY Thien Su "Tich Ban Nang" bar (NO Tich No bar for Than Huy Diet!) ----
        internal void PaintHud(mGraphics g)
        {
            Char me = Char.myCharz();
            if (me == null || me.divinePath != 1 || (me.divineFlags & 0x02) == 0)
                return;
            if (Event.current == null || Event.current.type != EventType.Repaint)
                return;

            int tenths = Mathf.Clamp(Mathf.RoundToInt(me.divineUiChargeSec * 10f), 0, 300);
            if (tenths != cachedUiTenths)
            {
                cachedUiTenths = tenths;
                float sec = tenths / 10f;
                float mult = 1f + sec * 0.08f;
                cachedUiText = string.Format("Tích Bản Năng: {0:0.0}s (×{1:0.00})", sec, mult);
            }

            float z = mGraphics.zoomLevel;
            float x = 86f * z;
            float y = 50f * z;
            float w = 132f * z;
            float h = 11f * z;
            float pct = tenths / 300f;

            GUI.color = new Color(0.04f, 0.08f, 0.16f, 0.85f);
            GUI.DrawTexture(new Rect(x, y, w, h), Texture2D.whiteTexture);
            GUI.color = new Color(0.32f, 0.86f, 1f, 0.95f);
            GUI.DrawTexture(new Rect(x + 1f, y + 1f, Math.Max(2f, (w - 2f) * pct), h - 2f), Texture2D.whiteTexture);
            GUI.color = Color.white;

            if (hudLabelStyle == null)
            {
                hudLabelStyle = new GUIStyle(GUI.skin.label)
                {
                    alignment = TextAnchor.MiddleCenter,
                    fontStyle = FontStyle.Bold,
                    normal = { textColor = Color.white }
                };
            }
            hudLabelStyle.fontSize = Math.Max(9, Mathf.RoundToInt(7.5f * z));
            tmpContent.text = cachedUiText;
            GUI.Label(new Rect(x, y - 1f, w, h + 2f), tmpContent, hudLabelStyle);
        }

        private void DrawHakaiTitle(float cx, float cy, float z, float alpha)
        {
            if (hakaiStyle == null)
            {
                hakaiStyle = new GUIStyle(GUI.skin.label)
                {
                    alignment = TextAnchor.MiddleCenter,
                    fontStyle = FontStyle.Bold
                };
            }
            int sz = Math.Max(16, Mathf.RoundToInt(22f * z));
            hakaiStyle.fontSize = sz;
            Rect r = new Rect(cx - 120f * z, cy - 22f * z, 240f * z, 44f * z);
            tmpContent.text = "H A K A I !";
            hakaiStyle.normal.textColor = new Color(0.85f, 0.15f, 1f, 0.95f * alpha);
            GUI.Label(new Rect(r.x - 1.5f, r.y + 1.5f, r.width, r.height), tmpContent, hakaiStyle);
            GUI.Label(new Rect(r.x + 1.5f, r.y + 1.5f, r.width, r.height), tmpContent, hakaiStyle);
            hakaiStyle.normal.textColor = new Color(1f, 0.92f, 0.42f, alpha);
            GUI.Label(r, tmpContent, hakaiStyle);
            if (cachedHakaiAlpha != 0) cachedHakaiAlpha = 0;
        }

        private static void DrawAdd(Texture2D tex, float cx, float cy, float w, float h, float deg, Color tint)
        {
            if (tex == null || tint.a <= 0.01f || w <= 0.5f || h <= 0.5f)
                return;
            Matrix4x4 prev = GUI.matrix;
            if (Mathf.Abs(deg) > 0.1f)
                GUIUtility.RotateAroundPivot(deg, new Vector2(cx, cy));
            Rect r = new Rect(cx - w * 0.5f, cy - h * 0.5f, w, h);
            if (addMat != null)
            {
                addMat.color = tint;
                UnityEngine.Graphics.DrawTexture(r, tex, addMat);
            }
            else
            {
                Color prevC = GUI.color;
                GUI.color = tint;
                GUI.DrawTexture(r, tex, ScaleMode.StretchToFill);
                GUI.color = prevC;
            }
            GUI.matrix = prev;
        }

        private static float EaseOutCubic(float t) { float u = 1f - t; return 1f - u * u * u; }
        private static float EaseOutBack(float t) { const float c1 = 1.70158f; const float c3 = c1 + 1f; float u = t - 1f; return 1f + c3 * u * u * u + c1 * u * u; }
        private static float QuadBezier(float p0, float p1, float p2, float t) { float u = 1f - t; return u * u * p0 + 2f * u * t * p1 + t * t * p2; }
    }
}
