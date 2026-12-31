using System;
using System.Collections.Generic;
using System.IO;
using System.Threading;
using Mod.ModHelper;
using UnityEngine;

namespace Mod.Background
{
    internal class GifImage : IBackground, IDisposable
    {
        private readonly object frameLock = new object();
        internal List<float> delays = new List<float>();
        internal int paintFrameIndex;
        long lastTimePaintAFrame;
        internal volatile bool isLoaded;
        private volatile bool isDisposed;
        internal float speed = 1f;

        public Texture2D[] Textures
        {
            get
            {
                lock (frameLock)
                    return frames.ToArray();
            }
        }
        List<Texture2D> frames = new List<Texture2D>();

        public bool IsLoaded => isLoaded;
        ScaleMode _scaleMode = ScaleMode.StretchToFill;
        public ScaleMode ScaleMode 
        { 
            get => _scaleMode; 
            set => _scaleMode = value; 
        }

        internal GifImage(string path)
        {
            if (string.IsNullOrEmpty(path) || !File.Exists(path))
                throw new FileNotFoundException("GIF background not found", path);
            ThreadPool.QueueUserWorkItem(_ =>
            {
                try
                {
                    byte[] data = File.ReadAllBytes(path);
                    using var decoder = new MG.GIF.Decoder(data);
                    var img = decoder.NextImage();
                    while (img != null && !isDisposed)
                    {
                        bool completed = false;
                        var frameImg = img;
                        MainThreadDispatcher.Dispatch(() =>
                        {
                            try
                            {
                                if (!isDisposed && frameImg != null)
                                {
                                    Texture2D tex = frameImg.CreateTexture();
                                    if (tex != null)
                                    {
                                        lock (frameLock)
                                        {
                                            frames.Add(tex);
                                            delays.Add(frameImg.Delay > 0 ? frameImg.Delay : 100f);
                                        }
                                    }
                                }
                            }
                            catch (Exception ex)
                            {
                                Debug.LogException(ex);
                            }
                            finally
                            {
                                completed = true;
                            }
                        });
                        int waitedMs = 0;
                        while (!completed && !isDisposed && waitedMs < 5000)
                        {
                            Thread.Sleep(10);
                            waitedMs += 10;
                        }
                        if (isDisposed || !completed)
                            break;
                        img = decoder.NextImage();
                    }
                    isLoaded = !isDisposed;
                }
                catch (Exception ex)
                {
                    Debug.LogException(ex);
                }
            });
        }

        public void Paint(mGraphics g, int x, int y)
        {
            if (isDisposed || !isLoaded)
            {
                GUI.DrawTexture(new Rect(x, y, Screen.width, Screen.height), Texture2D.blackTexture);
                return;
            }
            Texture2D curTex = null;
            float curDelay = 100f;
            lock (frameLock)
            {
                if (frames.Count == 0 || delays.Count == 0)
                    return;
                if (paintFrameIndex < 0 || paintFrameIndex >= frames.Count)
                    paintFrameIndex = 0;
                curTex = frames[paintFrameIndex];
                curDelay = delays[paintFrameIndex];
            }
            if (curTex != null)
                GUI.DrawTexture(new Rect(x, y, Screen.width, Screen.height), curTex, _scaleMode);
            float effSpeed = speed > 0.05f ? speed : 1f;
            if (mSystem.currentTimeMillis() - lastTimePaintAFrame > curDelay / effSpeed)
            {
                lastTimePaintAFrame = mSystem.currentTimeMillis();
                paintFrameIndex++;
            }
        }

        public void Dispose()
        {
            isDisposed = true;
            isLoaded = false;
            lock (frameLock)
            {
                for (int i = 0; i < frames.Count; i++)
                {
                    if (frames[i] != null)
                        mGraphics.QueueDestroyTexture(frames[i]);
                }
                frames.Clear();
                delays.Clear();
            }
        }
    }
}