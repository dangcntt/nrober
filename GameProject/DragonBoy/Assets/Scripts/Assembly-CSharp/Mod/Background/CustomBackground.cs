using Mod.CustomPanel;
using Mod.ModHelper.Menu;
using System;
using System.Collections.Generic;
using System.IO;
using System.IO.IsolatedStorage;
using System.Linq;
using System.Threading;
using UnityEngine;
using Mod.R;
#if UNITY_EDITOR || UNITY_STANDALONE
using SFB;
#endif

namespace Mod.Background
{
    internal class CustomBackground : IChatable
    {
        internal static readonly string[] PresetNames =
        {
            "Mặc định Map",
            "Vũ trụ Đêm",
            "Hoàng hôn Đỏ",
            "Cực quang",
            "Tối giản Dark",
            "Cyber Neon"
        };

        internal static bool isEnabled;
        internal static int ActivePresetId { get; private set; }

        internal static Dictionary<string, IBackground> customBgs = new Dictionary<string, IBackground>();
        private static readonly List<string> orderedPaths = new List<string>(8);
        private static readonly object pendingLock = new object();
        private static readonly List<string> pendingAddPaths = new List<string>(8);
        private static readonly Texture2D[] presetTextures = new Texture2D[6];

        static ScaleMode _defaultScaleMode = ScaleMode.StretchToFill;
        internal static ScaleMode DefaultScaleMode
        {
            get => _defaultScaleMode;
            set
            {
                _defaultScaleMode = value;
                if (_defaultScaleMode > ScaleMode.ScaleToFit)
                    _defaultScaleMode = 0;
                for (int i = 0; i < orderedPaths.Count; i++)
                {
                    string key = orderedPaths[i];
                    if (!overrideScaleMode.ContainsKey(key) && customBgs.TryGetValue(key, out IBackground bg) && bg != null)
                        bg.ScaleMode = _defaultScaleMode;
                }
            }
        }
        internal static Dictionary<string, ScaleMode> overrideScaleMode = new Dictionary<string, ScaleMode>();

        internal static int intervalChangeBg = 30000;
        static int bgIndex;
        static bool isAllBgsLoaded;
        static long lastTimeChangedBg;
        static bool isChangeBg = true;
        static float speed = 1f;
        static CustomBackground instance = new CustomBackground();

        internal static IBackground CurrentBg
        {
            get
            {
                if (orderedPaths.Count == 0)
                    return null;
                if (bgIndex < 0 || bgIndex >= orderedPaths.Count)
                    bgIndex = 0;
                return customBgs.TryGetValue(orderedPaths[bgIndex], out IBackground bg) ? bg : null;
            }
        }

        internal static bool HasActiveBackground() => isEnabled && (ActivePresetId > 0 || orderedPaths.Count > 0);

        internal static int CurrentCustomIndex => bgIndex;

        internal static List<string> GetOrderedPaths() => orderedPaths;

        internal static string GetScaleModeShortName()
        {
            switch (DefaultScaleMode)
            {
                case ScaleMode.ScaleAndCrop: return "Phủ kín";
                case ScaleMode.ScaleToFit: return "Vừa khung";
                default: return "Kéo đầy";
            }
        }

        internal static void CycleScaleMode()
        {
            ScaleMode next = DefaultScaleMode + 1;
            if (next > ScaleMode.ScaleToFit)
                next = ScaleMode.StretchToFill;
            DefaultScaleMode = next;
            SaveData();
            if (GameScr.info1 != null)
                GameScr.info1.addInfo("Tỉ lệ hình nền: " + GetScaleModeShortName(), 0);
        }

        internal static string GetCurrentDisplayName()
        {
            if (!isEnabled)
                return "Mặc định Map (đang tắt nền riêng)";
            if (ActivePresetId >= 1 && ActivePresetId < PresetNames.Length)
                return PresetNames[ActivePresetId];
            if (orderedPaths.Count > 0)
            {
                if (bgIndex < 0 || bgIndex >= orderedPaths.Count)
                    bgIndex = 0;
                return Path.GetFileName(orderedPaths[bgIndex]);
            }
            return "Chưa chọn ảnh / chủ đề";
        }

        internal static void SelectPreset(int presetId)
        {
            if (presetId <= 0 || presetId >= PresetNames.Length)
            {
                StopAllBackgroundVideo();
                ActivePresetId = 0;
                isEnabled = false;
                SaveData();
                if (GameScr.info1 != null)
                    GameScr.info1.addInfo("Hình nền: Mặc định Map", 0);
                return;
            }
            StopAllBackgroundVideo();
            ActivePresetId = presetId;
            isEnabled = true;
            SaveData();
            if (GameScr.info1 != null)
                GameScr.info1.addInfo("Đã đổi hình nền: " + PresetNames[presetId], 0);
        }

        internal static void SelectCustomAt(int index)
        {
            if (index < 0 || index >= orderedPaths.Count)
                return;
            StopAllBackgroundVideo();
            ActivePresetId = 0;
            isEnabled = true;
            bgIndex = index;
            lastTimeChangedBg = mSystem.currentTimeMillis();
            SaveData();
            if (GameScr.info1 != null)
                GameScr.info1.addInfo("Đã đổi hình nền: " + Path.GetFileName(orderedPaths[index]), 0);
        }

        private static void DisposeBackground(IBackground bg)
        {
            if (bg is IDisposable d)
            {
                try { d.Dispose(); }
                catch (Exception ex) { Debug.LogException(ex); }
            }
        }

        internal static void Cleanup()
        {
            StopAllBackgroundVideo();
            foreach (var bg in customBgs.Values)
                DisposeBackground(bg);
            customBgs.Clear();
            orderedPaths.Clear();
            for (int i = 0; i < presetTextures.Length; i++)
            {
                if (presetTextures[i] != null)
                {
                    mGraphics.QueueDestroyTexture(presetTextures[i]);
                    presetTextures[i] = null;
                }
            }
        }

        internal static void RemoveCustomAt(int index)
        {
            if (index < 0 || index >= orderedPaths.Count)
                return;
            string path = orderedPaths[index];
            if (customBgs.TryGetValue(path, out IBackground bg))
                DisposeBackground(bg);
            customBgs.Remove(path);
            orderedPaths.RemoveAt(index);
            overrideScaleMode.Remove(path);
            if (index < bgIndex)
                bgIndex--;
            else if (bgIndex >= orderedPaths.Count)
                bgIndex = 0;
            lastTimeChangedBg = mSystem.currentTimeMillis();
            if (orderedPaths.Count == 0 && ActivePresetId == 0)
                isEnabled = false;
            SaveData();
            if (GameScr.info1 != null)
                GameScr.info1.addInfo("Đã xóa hình nền: " + Path.GetFileName(path), 0);
        }

        internal static void NextBackground()
        {
            if (orderedPaths.Count == 0)
            {
                int nextPreset = (ActivePresetId + 1) % PresetNames.Length;
                SelectPreset(nextPreset);
                return;
            }
            int nextIdx = (ActivePresetId > 0) ? 0 : ((bgIndex + 1) % orderedPaths.Count);
            SelectCustomAt(nextIdx);
        }

        internal static void PrevBackground()
        {
            if (orderedPaths.Count == 0)
            {
                int prevPreset = (ActivePresetId - 1 + PresetNames.Length) % PresetNames.Length;
                SelectPreset(prevPreset);
                return;
            }
            int prevIdx = (ActivePresetId > 0) ? (orderedPaths.Count - 1) : ((bgIndex - 1 + orderedPaths.Count) % orderedPaths.Count);
            SelectCustomAt(prevIdx);
        }

        private static void RebuildOrderedPaths()
        {
            orderedPaths.Clear();
            foreach (string k in customBgs.Keys)
                orderedPaths.Add(k);
            if (bgIndex >= orderedPaths.Count)
                bgIndex = 0;
        }

        private static Texture2D GetPresetTexture(int id)
        {
            if (id < 1 || id >= presetTextures.Length)
                return null;
            if (presetTextures[id] != null)
                return presetTextures[id];

            const int w = 256;
            const int h = 144;
            Texture2D tex = new Texture2D(w, h, TextureFormat.RGBA32, false)
            {
                filterMode = FilterMode.Bilinear,
                wrapMode = TextureWrapMode.Clamp,
                anisoLevel = 0
            };
            Color[] pixels = new Color[w * h];
            for (int y = 0; y < h; y++)
            {
                float v = (float)y / (h - 1); // 0 bottom .. 1 top
                for (int x = 0; x < w; x++)
                {
                    float u = (float)x / (w - 1);
                    Color c;
                    switch (id)
                    {
                        case 1: // Vũ trụ Đêm
                            c = Color.Lerp(new Color(0.05f, 0.04f, 0.14f), new Color(0.01f, 0.02f, 0.07f), v);
                            float neb = Mathf.Exp(-Mathf.Pow((u - 0.62f) * 2.4f, 2f) - Mathf.Pow((v - 0.58f) * 3.0f, 2f));
                            float neb2 = Mathf.Exp(-Mathf.Pow((u - 0.28f) * 2.8f, 2f) - Mathf.Pow((v - 0.42f) * 3.2f, 2f));
                            c += new Color(0.18f, 0.06f, 0.32f, 0f) * neb * 0.85f;
                            c += new Color(0.04f, 0.20f, 0.35f, 0f) * neb2 * 0.7f;
                            break;
                        case 2: // Hoàng hôn Đỏ
                            if (v < 0.45f)
                                c = Color.Lerp(new Color(0.22f, 0.06f, 0.16f), new Color(0.86f, 0.34f, 0.20f), v / 0.45f);
                            else
                                c = Color.Lerp(new Color(0.86f, 0.34f, 0.20f), new Color(0.16f, 0.09f, 0.28f), (v - 0.45f) / 0.55f);
                            float sun = Mathf.Exp(-Mathf.Pow((u - 0.50f) * 5.2f, 2f) - Mathf.Pow((v - 0.42f) * 7.0f, 2f));
                            c = Color.Lerp(c, new Color(1.00f, 0.85f, 0.45f), sun * 0.85f);
                            break;
                        case 3: // Cực quang
                            c = Color.Lerp(new Color(0.02f, 0.06f, 0.12f), new Color(0.01f, 0.03f, 0.08f), v);
                            float wave = 0.58f + 0.10f * Mathf.Sin(u * 6.5f) + 0.05f * Mathf.Cos(u * 13f);
                            float band = Mathf.Exp(-Mathf.Pow((v - wave) * 6.0f, 2f));
                            Color aur = Color.Lerp(new Color(0.10f, 0.92f, 0.62f), new Color(0.32f, 0.52f, 0.98f), u);
                            c += aur * band * 0.55f;
                            break;
                        case 4: // Tối giản Dark
                            c = Color.Lerp(new Color(0.07f, 0.09f, 0.13f), new Color(0.03f, 0.04f, 0.07f), v);
                            float glow = Mathf.Exp(-Mathf.Pow((u - 0.5f) * 2.0f, 2f) - Mathf.Pow((v - 0.55f) * 2.2f, 2f));
                            c += new Color(0.06f, 0.09f, 0.14f, 0f) * glow * 0.6f;
                            break;
                        default: // 5: Cyber Neon
                            c = Color.Lerp(new Color(0.12f, 0.03f, 0.22f), new Color(0.02f, 0.04f, 0.13f), v);
                            float neon = Mathf.Exp(-Mathf.Pow((v - 0.30f) * 9.0f, 2f));
                            c += new Color(0.88f, 0.16f, 0.68f, 0f) * neon * 0.42f;
                            if (v < 0.32f && ((x % 16 == 0) || (y % 8 == 0)))
                                c += new Color(0.14f, 0.80f, 0.95f, 0f) * (0.18f * (1f - v / 0.32f));
                            break;
                    }
                    c.a = 1f;
                    pixels[y * w + x] = c;
                }
            }
            if (id == 1 || id == 3)
            {
                System.Random rng = new System.Random(id * 9973);
                int stars = id == 1 ? 150 : 75;
                for (int s = 0; s < stars; s++)
                {
                    int sx = rng.Next(0, w);
                    int sy = rng.Next(h / 4, h);
                    float br = 0.55f + (float)rng.NextDouble() * 0.45f;
                    pixels[sy * w + sx] = Color.Lerp(pixels[sy * w + sx], new Color(br, br, Mathf.Min(1f, br + 0.08f), 1f), 0.9f);
                }
            }
            tex.SetPixels(pixels);
            tex.Apply(false, true);
            presetTextures[id] = tex;
            return tex;
        }

        internal static void ShowMenu()
        {
            new MenuBuilder()
                .setChatPopup(Strings.customBgChatPopup)
                .addItem(orderedPaths.Count > 0, Strings.customBgOpenBgList, new MenuAction(() => CustomPanelMenu.Show(new CustomPanelMenuConfig()
                {
                    SetTabAction = SetTabCustomBackgroundPanel,
                    DoFireItemAction = DoFireCustomBackgroundListPanel,
                    PaintTabHeaderAction = PaintTabHeader,
                    PaintAction = PaintCustomBackgroundPanel
                })))
                .addItem(Strings.customBgAddNewBg, new MenuAction(SelectBackgrounds))
                .addItem(orderedPaths.Count > 0, Strings.customBgRemoveAll, new MenuAction(() =>
                {
                    foreach (IBackground bg in customBgs.Values)
                        DisposeBackground(bg);
                    customBgs.Clear();
                    orderedPaths.Clear();
                    bgIndex = 0;
                    if (ActivePresetId == 0)
                        isEnabled = false;
                    SaveData();
                    GameScr.info1.addInfo(Strings.customBgAllBgRemoved + '!', 0);
                }))
                .addItem(Strings.customBgAutoChangeBg + ": " + Strings.OnOffStatus(isChangeBg), new MenuAction(() =>
                {
                    isChangeBg = !isChangeBg;
                    lastTimeChangedBg = mSystem.currentTimeMillis();
                    SaveData();
                    GameScr.info1.addInfo(Strings.customBgAutoChangeBg + ": " + Strings.OnOffStatus(isChangeBg), 0);
                }))
                .addItem(Strings.customBgDefaultScaleModeTitle + ": " + DefaultScaleMode.GetName(), new MenuAction(() =>
                {
                    CycleScaleMode();
                }))
                .addItem(Strings.customBgSetTimeChange, new MenuAction(() =>
                {
                    ChatTextField.gI().strChat = Strings.inputTimeChangeBg;
                    ChatTextField.gI().tfChat.name = Strings.inputTimeChangeBgHint;
                    ChatTextField.gI().tfChat.setIputType(TField.INPUT_TYPE_NUMERIC);
                    ChatTextField.gI().startChat2(instance, string.Empty);
                }))
                .addItem(Strings.customBgChangeGifSpeed, new MenuAction(() =>
                {
                    ChatTextField.gI().strChat = Strings.customBgInputGifSpeed;
                    ChatTextField.gI().tfChat.name = Strings.speed;
                    ChatTextField.gI().tfChat.setIputType(TField.INPUT_TYPE_ANY);
                    ChatTextField.gI().startChat2(instance, string.Empty);
                    ChatTextField.gI().tfChat.setText(speed.ToString());
                }))
                .start();
        }

        internal static void StopAllBackgroundVideo()
        {
            foreach (BackgroundVideo backgroundVideo in customBgs.Values.OfType<BackgroundVideo>())
            {
                if (backgroundVideo.isPlaying)
                    backgroundVideo.Stop();
            }
        }

        internal static void SelectBackgrounds()
        {
            new Thread(delegate ()
            {
                string[] paths = null;
#if UNITY_STANDALONE || UNITY_EDITOR
                ExtensionFilter[] extensions = new ExtensionFilter[]
                {
                    new ExtensionFilter(Strings.imageVideoFile, "png", "jpg", "jpeg", "gif", "mp4"),
                    new ExtensionFilter(Strings.allFileTypes, "*"),
                };
                paths = StandaloneFileBrowser.OpenFilePanel(Strings.customBgSelectBgFiles, "", extensions, true);
#elif UNITY_ANDROID
                paths = EHVN.FileChooser.Open(new string[] { "image/*", "video/mp4" });
#endif
                if (paths == null || paths.Length == 0)
                    return;
                lock (pendingLock)
                {
                    for (int i = 0; i < paths.Length; i++)
                    {
                        if (!string.IsNullOrEmpty(paths[i]))
                            pendingAddPaths.Add(paths[i]);
                    }
                }
            })
            { IsBackground = true }.Start();
        }

        internal static void Update()
        {
            string lastAddedPath = null;
            lock (pendingLock)
            {
                if (pendingAddPaths.Count > 0)
                {
                    for (int i = 0; i < pendingAddPaths.Count; i++)
                    {
                        string p = pendingAddPaths[i];
                        if (!customBgs.ContainsKey(p))
                        {
                            customBgs[p] = null;
                            orderedPaths.Add(p);
                        }
                        lastAddedPath = p;
                    }
                    pendingAddPaths.Clear();
                    isAllBgsLoaded = false;
                }
            }

            if (isAllBgsLoaded)
                return;

            for (int i = orderedPaths.Count - 1; i >= 0; i--)
            {
                string path = orderedPaths[i];
                try
                {
                    if (customBgs.TryGetValue(path, out IBackground existing) && existing != null && existing.IsLoaded)
                        continue;
                    IBackground loaded;
                    if (path.EndsWith(".gif", StringComparison.OrdinalIgnoreCase))
                        loaded = new GifImage(path);
                    else if (path.EndsWith(".mp4", StringComparison.OrdinalIgnoreCase))
                        loaded = new BackgroundVideo(path);
                    else
                        loaded = new StaticImage(path);

                    loaded.ScaleMode = overrideScaleMode.TryGetValue(path, out ScaleMode sm) ? sm : DefaultScaleMode;
                    customBgs[path] = loaded;
                }
                catch (FileNotFoundException)
                {
                    customBgs.Remove(path);
                    orderedPaths.RemoveAt(i);
                }
                catch (IsolatedStorageException)
                {
                    customBgs.Remove(path);
                    orderedPaths.RemoveAt(i);
                }
                catch (Exception ex)
                {
                    Debug.LogException(ex);
                    customBgs.Remove(path);
                    orderedPaths.RemoveAt(i);
                }
            }

            if (!string.IsNullOrEmpty(lastAddedPath))
            {
                int idx = orderedPaths.IndexOf(lastAddedPath);
                if (idx >= 0)
                {
                    StopAllBackgroundVideo();
                    ActivePresetId = 0;
                    isEnabled = true;
                    bgIndex = idx;
                    if (GameScr.info1 != null)
                        GameScr.info1.addInfo("Đã đổi hình nền: " + Path.GetFileName(lastAddedPath), 0);
                }
            }
            if (bgIndex >= orderedPaths.Count)
                bgIndex = 0;
            lastTimeChangedBg = mSystem.currentTimeMillis();
            isAllBgsLoaded = true;
            SaveData();
        }

        internal static void Paint(mGraphics g)
        {
            if (!isEnabled)
                return;
            try
            {
                if (ActivePresetId >= 1 && ActivePresetId < presetTextures.Length)
                {
                    Texture2D presetTex = GetPresetTexture(ActivePresetId);
                    if (presetTex != null)
                        GUI.DrawTexture(new Rect(0, 0, Screen.width, Screen.height), presetTex, ScaleMode.StretchToFill);
                    return;
                }

                if (orderedPaths.Count <= 0)
                    return;
                if (bgIndex < 0 || bgIndex >= orderedPaths.Count)
                    bgIndex = 0;
                string key = orderedPaths[bgIndex];
                if (!customBgs.TryGetValue(key, out IBackground background) || background == null)
                    return;
                if (background is BackgroundVideo backgroundVideo && !backgroundVideo.isPlaying)
                {
                    if (!backgroundVideo.IsLoaded && !backgroundVideo.isPreparing)
                        backgroundVideo.Prepare();
                    backgroundVideo.Play();
                }
                if (background is GifImage gif && gif.speed != speed)
                    gif.speed = speed;
                background.Paint(g, 0, 0);

                if (isChangeBg && orderedPaths.Count > 1)
                {
                    long now = mSystem.currentTimeMillis();
                    if (now - lastTimeChangedBg > intervalChangeBg - 2000)
                    {
                        int nextIdx = (bgIndex + 1) % orderedPaths.Count;
                        if (customBgs.TryGetValue(orderedPaths[nextIdx], out IBackground nextBg)
                            && nextBg is BackgroundVideo nextVid && !nextVid.isPreparing && !nextVid.IsLoaded)
                        {
                            nextVid.Prepare();
                        }
                    }
                    if (now - lastTimeChangedBg > intervalChangeBg)
                    {
                        lastTimeChangedBg = now;
                        if (background is BackgroundVideo curVid && curVid.isPlaying)
                            curVid.Stop();
                        bgIndex = (bgIndex + 1) % orderedPaths.Count;
                    }
                }
            }
            catch (Exception ex) { Debug.LogException(ex); }
        }

        internal static void PaintCustomBackgroundPanel(Panel panel, mGraphics g)
        {
            g.setClip(GameCanvas.panel.xScroll, GameCanvas.panel.yScroll, GameCanvas.panel.wScroll, GameCanvas.panel.hScroll);
            g.translate(0, -GameCanvas.panel.cmy);
            g.setColor(0);
            if (orderedPaths.Count != GameCanvas.panel.currentListLength)
                return;
            int offset = Math.Max(panel.cmy / panel.ITEM_HEIGHT, 0);
            for (int i = offset; i < Mathf.Clamp(offset + panel.hScroll / panel.ITEM_HEIGHT + 2, 0, panel.currentListLength); i++)
            {
                string path = orderedPaths[i];
                int xScroll = GameCanvas.panel.xScroll;
                int yScroll = GameCanvas.panel.yScroll + i * GameCanvas.panel.ITEM_HEIGHT;
                int wScroll = GameCanvas.panel.wScroll;
                int itemHeight = GameCanvas.panel.ITEM_HEIGHT - 1;
                if (ActivePresetId == 0 && bgIndex == i)
                    g.setColor((i != GameCanvas.panel.selected) ? new Color(.5f, 1, 0) : new Color(.375f, .75f, 0));
                else
                    g.setColor((i != GameCanvas.panel.selected) ? 0xE7DFD2 : 0xF9FF4A);
                g.fillRect(xScroll, yScroll, wScroll, itemHeight);
                mFont.tahoma_7_green2.drawString(g, i + 1 + ". " + Path.GetFileName(path), xScroll + 5, yScroll, 0);
                mFont.tahoma_7_blue.drawString(g, $"{Strings.fullPath}: {path}", xScroll + 5, yScroll + 11, 0);
            }
            GameCanvas.panel.paintScrollArrow(g);
        }

        internal static void PaintTabHeader(Panel panel, mGraphics g) => PaintPanelTemplates.PaintTabHeaderTemplate(panel, g, Strings.customBgList);

        internal static void SetTabCustomBackgroundPanel(Panel panel) => SetTabPanelTemplates.setTabListTemplate(panel, customBgs);

        internal static void DoFireCustomBackgroundListPanel(Panel panel)
        {
            int selected = panel.selected;
            if (selected < 0 || selected >= orderedPaths.Count)
                return;
            string key = orderedPaths[selected];
            IBackground val = customBgs.TryGetValue(key, out IBackground b) ? b : null;
            new MenuBuilder()
                .addItem(ActivePresetId != 0 || bgIndex != selected, Strings.customBgSwitchToThisBg, new MenuAction(() =>
                {
                    SelectCustomAt(selected);
                }))
                .addItem(Strings.delete, new MenuAction(() =>
                {
                    RemoveCustomAt(selected);
                    SetTabCustomBackgroundPanel(panel);
                }))
                .addItem(val != null, Strings.customBgScaleMode + ": " + (val != null ? val.ScaleMode.GetName() : ""), new MenuAction(() =>
                {
                    if (val == null) return;
                    if (overrideScaleMode.ContainsKey(key))
                        overrideScaleMode[key]++;
                    else
                        overrideScaleMode.Add(key, val.ScaleMode + 1);
                    if (overrideScaleMode[key] > ScaleMode.ScaleToFit)
                        overrideScaleMode[key] = 0;
                    val.ScaleMode = overrideScaleMode[key];
                    SaveData();
                    GameScr.info1.addInfo(Strings.customBgScaleMode + ": " + overrideScaleMode[key].GetName(), 0);
                }))
                .addItem(val != null && overrideScaleMode.ContainsKey(key), Strings.customBgResetScaleModeToDefault, new MenuAction(() =>
                {
                    if (overrideScaleMode.ContainsKey(key))
                        overrideScaleMode.Remove(key);
                    if (val != null)
                        val.ScaleMode = DefaultScaleMode;
                    SaveData();
                }))
                .setPos(panel.X, (selected + 1) * panel.ITEM_HEIGHT - panel.cmy + panel.yScroll)
                .start();
            string fileName = Path.GetFileName(key);
            panel.cp = new ChatPopup();
            panel.cp.isClip = false;
            panel.cp.sayWidth = 180;
            panel.cp.cx = 3 + panel.X;
            if (panel.X != 0)
                panel.cp.cx -= Res.abs(panel.cp.sayWidth - panel.W) + 8;
            panel.cp.says = mFont.tahoma_7_red.splitFontArray("|0|2|" + fileName + "\n--\n|6|" + Strings.fullPath + ": " + key, panel.cp.sayWidth - 10);
            panel.cp.delay = 10000000;
            panel.cp.c = null;
            panel.cp.sayRun = 7;
            panel.cp.ch = 15 - panel.cp.sayRun + panel.cp.says.Length * 12 + 10;
            if (panel.cp.ch > GameCanvas.h - 80)
            {
                panel.cp.ch = GameCanvas.h - 80;
                panel.cp.lim = panel.cp.says.Length * 12 - panel.cp.ch + 17;
                if (panel.cp.lim < 0)
                    panel.cp.lim = 0;
                ChatPopup.cmyText = 0;
                panel.cp.isClip = true;
            }
            panel.cp.cy = GameCanvas.menu.menuY - panel.cp.ch;
            while (panel.cp.cy < 10)
            {
                panel.cp.cy++;
                GameCanvas.menu.menuY++;
            }
            panel.cp.mH = 0;
            panel.cp.strY = 10;
        }

        internal static void LoadData()
        {
            try
            {
                overrideScaleMode.Clear();
                foreach (IBackground bg in customBgs.Values)
                    DisposeBackground(bg);
                customBgs.Clear();
                orderedPaths.Clear();
                if (Utils.TryLoadDataString("custom_bg_override_scale_modes", out string str))
                {
                    foreach (string item in str.Split(Environment.NewLine.ToCharArray(), StringSplitOptions.RemoveEmptyEntries))
                    {
                        string[] data = item.Split('|');
                        if (data.Length >= 2 && Enum.TryParse(data[1], out ScaleMode parsed))
                            overrideScaleMode[data[0]] = parsed;
                    }
                }
                if (Utils.TryLoadDataString("custom_bg_paths", out string bgPaths))
                {
                    foreach (string path in bgPaths.Split('|'))
                    {
                        if (!string.IsNullOrEmpty(path) && !customBgs.ContainsKey(path))
                            customBgs[path] = null;
                    }
                }
                RebuildOrderedPaths();
                isAllBgsLoaded = false;
                Utils.TryLoadDataBool("custom_bg_change", out isChangeBg);
                if (Utils.TryLoadDataLong("custom_bg_index", out long value))
                    bgIndex = (int)value;
                if (Utils.TryLoadDataLong("custom_bg_preset", out long presetVal))
                    ActivePresetId = Mathf.Clamp((int)presetVal, 0, PresetNames.Length - 1);
                if (Utils.TryLoadDataLong("custom_bg_default_scale_mode", out long value2))
                    _defaultScaleMode = (ScaleMode)(int)value2;
                if (bgIndex >= orderedPaths.Count || bgIndex < 0)
                    bgIndex = 0;
                if (Utils.TryLoadDataDouble("custom_bg_gif_speed", out double value3))
                    speed = Mathf.Clamp((float)value3, 0.1f, 100f);
                if (Utils.TryLoadDataLong("custom_bg_interval", out long value4))
                    intervalChangeBg = (int)value4;
            }
            catch (Exception ex) { Debug.LogException(ex); }
        }

        internal static void SaveData()
        {
            string data = string.Join("|", orderedPaths.ToArray());
            Utils.SaveData("custom_bg_paths", data);
            Utils.SaveData("custom_bg_change", isChangeBg);
            Utils.SaveData("custom_bg_index", bgIndex);
            Utils.SaveData("custom_bg_preset", ActivePresetId);
            Utils.SaveData("custom_bg_gif_speed", speed);
            Utils.SaveData("custom_bg_interval", intervalChangeBg);
            Utils.SaveData("custom_bg_default_scale_mode", (int)DefaultScaleMode);
            Utils.SaveData("custom_bg_override_scale_modes", string.Join(Environment.NewLine, overrideScaleMode.Select(kVP => kVP.Key + '|' + kVP.Value)));
        }

        internal static void SetState(bool value)
        {
            isEnabled = value;
            if (!value)
                StopAllBackgroundVideo();
            SaveData();
        }

        public void onChatFromMe(string text, string to)
        {
            if (string.IsNullOrEmpty(text))
            {
                onCancelChat();
                return;
            }
            if (ChatTextField.gI().strChat == Strings.customBgInputGifSpeed)
            {
                try
                {
                    float value = float.Parse(text);
                    if (value > 10f || value < 0.1f)
                        GameCanvas.startOKDlg(string.Format(Strings.inputNumberOutOfRange, 0.1, 10) + '!');
                    else
                    {
                        if (value != speed)
                            speed = value;
                        GameScr.info1.addInfo(string.Format(Strings.valueChanged, Strings.customBgGifSpeed, value) + '!', 0);
                        SaveData();
                    }
                }
                catch (Exception)
                {
                    GameCanvas.startOKDlg(Strings.invalidValue + '!');
                }
            }
            else if (ChatTextField.gI().strChat == Strings.inputTimeChangeBg)
            {
                try
                {
                    int value = int.Parse(text);
                    if (value < 10)
                        GameCanvas.startOKDlg(string.Format(Strings.inputNumberMustBeBiggerThanOrEqual, 10) + '!');
                    else
                    {
                        intervalChangeBg = value * 1000;
                        GameScr.info1.addInfo(string.Format(Strings.valueChanged, Strings.setTimeChangeCustomBgTitle.ToLower(), value) + '!', 0);
                        SaveData();
                    }
                }
                catch (Exception)
                {
                    GameCanvas.startOKDlg(Strings.invalidValue + '!');
                }
            }
            onCancelChat();
        }

        public void onCancelChat() => ChatTextField.gI().ResetTF();
    }
}
