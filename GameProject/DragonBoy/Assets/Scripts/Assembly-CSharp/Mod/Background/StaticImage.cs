using System;
using System.Collections.Generic;
using System.IO;
using System.Linq;
using System.Text;
using UnityEngine;

namespace Mod.Background
{
    internal class StaticImage : IBackground, IDisposable
    {
        Texture2D texture = new Texture2D(1, 1);
        bool isLoaded;
        ScaleMode _scaleMode = ScaleMode.StretchToFill;
        public ScaleMode ScaleMode
        {
            get => _scaleMode;
            set => _scaleMode = value;
        }

        internal StaticImage(string path)
        {
            byte[] imageData;
            using (FileStream stream = new FileStream(path, FileMode.Open, FileAccess.Read, FileShare.Read))
            {
                imageData = new byte[stream.Length];
                int read = 0;
                while (read < imageData.Length)
                {
                    int n = stream.Read(imageData, read, imageData.Length - read);
                    if (n <= 0)
                        break;
                    read += n;
                }
            }
            texture.LoadImage(imageData, false);
            texture.anisoLevel = 0;
            texture.filterMode = FilterMode.Bilinear;
            texture.mipMapBias = 0f;
            texture.wrapMode = TextureWrapMode.Clamp;
            isLoaded = true;
        }

        public Texture2D[] Textures => texture != null ? new Texture2D[] { texture } : Array.Empty<Texture2D>();

        public bool IsLoaded => isLoaded && texture != null;

        public void Paint(mGraphics g, int x, int y)
        {
            if (texture != null)
                GUI.DrawTexture(new Rect(x, y, Screen.width, Screen.height), texture, _scaleMode);
        }

        public void Dispose()
        {
            isLoaded = false;
            if (texture != null)
            {
                mGraphics.QueueDestroyTexture(texture);
                texture = null;
            }
        }
    }
}
