using System;
using System.IO;
using UnityEngine;
using UnityEngine.Video;

namespace Mod.Background
{
    internal class BackgroundVideo : IBackground, IDisposable
    {
        static VideoPlayer[] videoPlayers;
        internal bool isPreparing;
        internal string url;
        long lastTimeCheckTime;
        int videoPlayerIndex;
        VideoPlayer subscribedPlayer;
        double lastTime;
        ScaleMode _scaleMode = ScaleMode.StretchToFill;
        public ScaleMode ScaleMode
        {
            get => _scaleMode;
            set => _scaleMode = value;
        }

        private static VideoPlayer[] EnsurePlayers()
        {
            if (videoPlayers == null || videoPlayers.Length == 0)
            {
                GameObject cam = GameObject.Find("Main Camera");
                if (cam != null)
                    videoPlayers = cam.GetComponents<VideoPlayer>();
            }
            return videoPlayers;
        }

        private VideoPlayer ActivePlayer
        {
            get
            {
                VideoPlayer[] players = EnsurePlayers();
                if (players == null || players.Length == 0)
                    return null;
                if (videoPlayerIndex < 0 || videoPlayerIndex >= players.Length)
                    videoPlayerIndex = 0;
                return players[videoPlayerIndex];
            }
        }

        internal BackgroundVideo(string path)
        {
            if (!Directory.Exists(Path.GetDirectoryName(path)) || !File.Exists(path))
                throw new FileNotFoundException();
            url = path;
        }

        public void Paint(mGraphics g, int x, int y)
        {
            VideoPlayer vp = ActivePlayer;
            if (vp == null)
                return;
            if (mSystem.currentTimeMillis() - lastTimeCheckTime > 5000)
            {
                lastTimeCheckTime = mSystem.currentTimeMillis();
                if (vp.time == lastTime)
                {
                    vp.Stop();
                    vp.Play();
                    vp.time = lastTime;
                }
            }
            lastTime = vp.time;
            if (vp.texture != null)
                GUI.DrawTexture(new Rect(x, y, Screen.width, Screen.height), vp.texture, _scaleMode);
        }

        internal void Stop()
        {
            VideoPlayer vp = ActivePlayer;
            if (vp != null)
                vp.Stop();
        }

        internal void Play()
        {
            VideoPlayer vp = ActivePlayer;
            if (vp != null)
                vp.Play();
        }

        internal void Prepare()
        {
            VideoPlayer[] players = EnsurePlayers();
            if (players == null || players.Length == 0)
                return;
            if (subscribedPlayer != null)
            {
                subscribedPlayer.prepareCompleted -= BackgroundVideo_prepareCompleted;
                subscribedPlayer = null;
            }
            isPreparing = true;
            for (int i = 0; i < players.Length; i++)
            {
                videoPlayerIndex++;
                if (videoPlayerIndex >= players.Length)
                    videoPlayerIndex = 0;
                if (players[videoPlayerIndex] != null && !players[videoPlayerIndex].isPlaying)
                    break;
            }
            VideoPlayer vp = players[videoPlayerIndex];
            if (vp == null)
            {
                isPreparing = false;
                return;
            }
            vp.url = url;
            subscribedPlayer = vp;
            vp.prepareCompleted += BackgroundVideo_prepareCompleted;
            vp.Prepare();
        }

        private void BackgroundVideo_prepareCompleted(VideoPlayer source)
        {
            isPreparing = false;
            if (source != null)
                source.prepareCompleted -= BackgroundVideo_prepareCompleted;
            if (subscribedPlayer == source)
                subscribedPlayer = null;
        }

        public void Dispose()
        {
            isPreparing = false;
            if (subscribedPlayer != null)
            {
                subscribedPlayer.prepareCompleted -= BackgroundVideo_prepareCompleted;
                subscribedPlayer = null;
            }
            VideoPlayer vp = ActivePlayer;
            if (vp != null && vp.isPlaying)
                vp.Stop();
        }

        internal bool isPlaying
        {
            get
            {
                VideoPlayer vp = ActivePlayer;
                return vp != null && vp.isPlaying;
            }
        }

        public Texture2D[] Textures => throw new NotSupportedException("Video does not have an array of texture!");

        public bool IsLoaded
        {
            get
            {
                VideoPlayer vp = ActivePlayer;
                return vp != null && vp.isPrepared;
            }
        }
    }
}
