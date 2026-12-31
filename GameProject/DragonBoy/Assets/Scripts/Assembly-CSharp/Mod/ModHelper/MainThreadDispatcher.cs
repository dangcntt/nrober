using System;
using System.Collections.Generic;
using System.Linq;
using System.Text;

namespace Mod.ModHelper
{
    public class MainThreadDispatcher
    {
        private static readonly Queue<Action> Queue = new Queue<Action>();
        private static readonly object QueueLock = new object();

        /// <summary>
        /// Thực hiện các hành động trong Thread chính của game tránh xung đột
        /// </summary>
        /// <param name="action"></param>
        public static void Dispatch(Action action)
        {
            if (action == null)
                return;
            lock (QueueLock)
            {
                Queue.Enqueue(action);
            }
        }

        public static void update()
        {
            while (true)
            {
                Action next = null;
                lock (QueueLock)
                {
                    if (Queue.Count == 0)
                        break;
                    next = Queue.Dequeue();
                }
                if (next == null)
                    continue;
                try
                {
                    next.Invoke();
                }
                catch (Exception ex)
                {
                    UnityEngine.Debug.LogException(ex);
                }
            }
        }
    }
}
