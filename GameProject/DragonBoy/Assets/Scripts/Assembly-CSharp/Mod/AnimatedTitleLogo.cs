using System;
using System.Collections.Generic;
using System.Threading;
using UnityEngine;

namespace Mod
{
    internal static class AnimatedTitleLogo
    {
        private const string RESOURCE_PATH = "Brand/logo_trathutuoitho_gif";

        private static int startedFlag = 0;
        private static volatile bool isReady = false;
        private static volatile bool failed = false;

        private static int frameW = 0;
        private static int frameH = 0;
        private static List<Color32[]> frames = new List<Color32[]>();
        private static List<int> delaysMs = new List<int>();

        private static Texture2D liveTexture;
        private static Texture2D staticFallbackLogo;
        private static int currentFrame = 0;
        private static int uploadedFrame = -1;
        private static float lastFrameTime = 0f;

        private static Texture2D GetStaticLogo()
        {
            if (staticFallbackLogo == null)
                staticFallbackLogo = Resources.Load<Texture2D>("Brand/logo_emblem");
            return staticFallbackLogo;
        }

        internal static void EnsureStarted()
        {
            if (Application.isMobilePlatform)
            {
                startedFlag = 1;
                return;
            }
            if (Interlocked.CompareExchange(ref startedFlag, 1, 0) != 0)
                return;

            try
            {
                TextAsset asset = Resources.Load<TextAsset>(RESOURCE_PATH);
                if (asset == null)
                {
                    Debug.LogWarning($"Không tìm thấy tài nguyên logo động: {RESOURCE_PATH}");
                    failed = true;
                    return;
                }
                byte[] gifBytes = asset.bytes;
                Resources.UnloadAsset(asset);
                if (gifBytes == null || gifBytes.Length == 0)
                {
                    failed = true;
                    return;
                }

                ThreadPool.QueueUserWorkItem(_ => DecodeWorker(gifBytes));
            }
            catch (Exception ex)
            {
                Debug.LogWarning($"Lỗi khởi tạo logo động: {ex.Message}");
                failed = true;
            }
        }

        private static void DecodeWorker(byte[] gifBytes)
        {
            try
            {
                List<Color32[]> decodedFrames = new List<Color32[]>(64);
                List<int> decodedDelays = new List<int>(64);
                int outW = 0;
                int outH = 0;

                using (var decoder = new MG.GIF.Decoder(gifBytes))
                {
                    var img = decoder.NextImage();
                    while (img != null)
                    {
                        if (img.RawImage != null && img.Width > 1 && img.Height > 1)
                        {
                            Color32[] ds = Downsample2x(img.RawImage, img.Width, img.Height, out int w2, out int h2);
                            if (outW == 0)
                            {
                                outW = w2;
                                outH = h2;
                            }
                            if (w2 == outW && h2 == outH)
                            {
                                decodedFrames.Add(ds);
                                decodedDelays.Add(img.Delay > 0 ? img.Delay : 33);
                            }
                        }
                        img = decoder.NextImage();
                    }
                }

                if (decodedFrames.Count > 0 && outW > 0 && outH > 0)
                {
                    frameW = outW;
                    frameH = outH;
                    frames = decodedFrames;
                    delaysMs = decodedDelays;
                    isReady = true;
                }
                else
                {
                    failed = true;
                }
            }
            catch (Exception ex)
            {
                Debug.LogWarning($"Lỗi giải mã logo GIF động: {ex.Message}");
                failed = true;
            }
        }

        private static Color32[] Downsample2x(Color32[] src, int sw, int sh, out int dw, out int dh)
        {
            dw = sw / 2;
            dh = sh / 2;
            Color32[] dst = new Color32[dw * dh];

            for (int y = 0; y < dh; y++)
            {
                int sy0 = y * 2;
                int row0 = sy0 * sw;
                int row1 = (sy0 + 1) * sw;
                int dRow = y * dw;
                for (int x = 0; x < dw; x++)
                {
                    int sx0 = x * 2;
                    Color32 c00 = src[row0 + sx0];
                    Color32 c10 = src[row0 + sx0 + 1];
                    Color32 c01 = src[row1 + sx0];
                    Color32 c11 = src[row1 + sx0 + 1];

                    int sumA = c00.a + c10.a + c01.a + c11.a;
                    if (sumA == 0)
                    {
                        dst[dRow + x] = new Color32(0, 0, 0, 0);
                        continue;
                    }
                    int r = (c00.r * c00.a + c10.r * c10.a + c01.r * c01.a + c11.r * c11.a) / sumA;
                    int g = (c00.g * c00.a + c10.g * c10.a + c01.g * c01.a + c11.g * c11.a) / sumA;
                    int b = (c00.b * c00.a + c10.b * c10.a + c01.b * c01.a + c11.b * c11.a) / sumA;
                    dst[dRow + x] = new Color32((byte)r, (byte)g, (byte)b, (byte)(sumA >> 2));
                }
            }
            return dst;
        }

        internal static Texture2D GetLiveTexture()
        {
            if (Application.isMobilePlatform)
                return GetStaticLogo();

            EnsureStarted();

            if (!isReady || failed || frames == null || frames.Count == 0)
                return null;

            if (liveTexture == null)
            {
                liveTexture = new Texture2D(frameW, frameH, TextureFormat.RGBA32, false)
                {
                    filterMode = FilterMode.Bilinear,
                    wrapMode = TextureWrapMode.Clamp
                };
                uploadedFrame = -1;
                lastFrameTime = Time.realtimeSinceStartup;
            }

            float now = Time.realtimeSinceStartup;
            float delaySec = delaysMs[currentFrame] / 1000f;
            if (delaySec < 0.016f) delaySec = 0.016f;
            if (now - lastFrameTime >= delaySec)
            {
                int steps = Mathf.Clamp(Mathf.FloorToInt((now - lastFrameTime) / delaySec), 1, 5);
                currentFrame = (currentFrame + steps) % frames.Count;
                lastFrameTime = now;
            }

            if (uploadedFrame != currentFrame && (Event.current == null || Event.current.type == EventType.Repaint))
            {
                liveTexture.SetPixels32(frames[currentFrame]);
                liveTexture.Apply(false, false);
                uploadedFrame = currentFrame;
            }

            return liveTexture;
        }

        internal static void Draw(mGraphics g, float centerXLogical, float bottomOrCenterYLogical, float maxLogicalH, bool alignBottom, Image fallbackImage, int fallbackAnchor)
        {
            if (Event.current != null && Event.current.type != EventType.Repaint)
                return;

            Texture2D tex = GetLiveTexture();
            if (tex == null)
            {
                if (fallbackImage != null && g != null)
                    g.drawImage(fallbackImage, Mathf.RoundToInt(centerXLogical), Mathf.RoundToInt(bottomOrCenterYLogical), fallbackAnchor);
                return;
            }

            float z = Mathf.Max(1, mGraphics.zoomLevel);
            float tx = g != null ? g.getTranslateX() : 0f;
            float ty = g != null ? g.getTranslateY() : 0f;

            float aspect = frameH > 0 ? (frameW / (float)frameH) : 1.35f;
            float drawH = maxLogicalH * z;
            float drawW = drawH * aspect;
            float cx = (centerXLogical + tx) * z;
            float cy = (bottomOrCenterYLogical + ty) * z;

            float rx = cx - drawW * 0.5f;
            float ry = alignBottom ? (cy - drawH) : (cy - drawH * 0.5f);

            GUI.DrawTexture(new Rect(rx, ry, drawW, drawH), tex, ScaleMode.ScaleToFit, true);
        }
    }
}
