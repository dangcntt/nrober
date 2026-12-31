using System;
using System.Linq;
using System.Reflection;

namespace Mod.ModHelper.CommandMod
{
    internal static class CommandUtils
    {
        private const BindingFlags STATIC_VOID =
            BindingFlags.Public | BindingFlags.NonPublic |
            BindingFlags.Static |
            BindingFlags.InvokeMethod;

        #region Get Methods
        /// <summary>
        /// Lấy danh sách các hàm trong theo tên của class.
        /// </summary>
        /// <remarks> Lưu ý:
        /// <list type="bullet">
        /// <item><description>Chỉ lấy các hàm public static void.</description></item>
        /// <item><description>Tên class phải bao gồm cả namespace.</description></item>
        /// </list>
        /// </remarks>
        /// <param name="typeFullName"></param>
        /// <returns>Danh sách các hàm trong class.</returns>
        private static Type[] GetSafeTypes()
        {
            try
            {
                return typeof(CommandUtils).Assembly.GetTypes();
            }
            catch (ReflectionTypeLoadException ex)
            {
                return ex.Types != null ? ex.Types.Where(t => t != null).ToArray() : new Type[0];
            }
            catch
            {
                return new Type[0];
            }
        }

        public static MethodInfo[] getMethods(string typeFullName)
        {
            if (string.IsNullOrEmpty(typeFullName))
                return null;
            Type target = GetSafeTypes().FirstOrDefault(x => x != null && x.FullName != null && string.Equals(x.FullName, typeFullName, StringComparison.OrdinalIgnoreCase));
            return target != null ? target.GetMethods(STATIC_VOID) : null;
        }

        /// <summary>
        /// Lấy danh sách tất cả các hàm của tệp Assembly-CSharp.dll.
        /// </summary>
        /// <remarks> Lưu ý:
        /// <list type="bullet">
        /// <item><description>Chỉ lấy các hàm public static void.</description></item>
        /// <item><description>Tên class phải bao gồm cả namespace.</description></item>
        /// </list>
        /// </remarks>
        /// <returns>Danh sách các hàm của Assembly hiện tại.</returns>
        public static MethodInfo[] GetMethods()
        {
            return GetSafeTypes()
                .Where(x => x != null && x.IsClass)
                .SelectMany(x => x.GetMethods(STATIC_VOID))
                .ToArray();
        }
        #endregion
    }
}
