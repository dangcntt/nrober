namespace Mod
{
    /// <summary>
    /// Cấu hình endpoint tập trung cho Local Dev và Production.
    /// Mặc định (không truyền -prodBuild): trỏ về server local 127.0.0.1:14445 (kèm mục chọn server thật để test).
    /// Khi build phát hành với cờ -prodBuild (extraScriptingDefines: PROD_BUILD): trỏ thẳng về server chính thức.
    /// </summary>
    internal static class ServerEndpointConfig
    {
#if PROD_BUILD
        internal const string DEFAULT_IP = "163.227.231.243";
        internal const string SERVER_LIST = "Trả Thù Tuổi Thơ:163.227.231.243:14445:0:0:0,0,0";
        internal const string LINK_WEB = "https://trathutuoitho.online";
        internal const string LINK_GET_HOST = "https://trathutuoitho.online/mod/server_extra.php";
        internal const string RMS_NRLINK = "NRlink4";
        internal const string RMS_LINK_KEY = "dynamic_linkweb_v2";
#else
        internal const string DEFAULT_IP = "127.0.0.1";
        internal const string SERVER_LIST = "Local Dev:127.0.0.1:14445:0:0:0,Trả Thù Tuổi Thơ:163.227.231.243:14445:0:0:0,0,0";
        internal const string LINK_WEB = "https://trathutuoitho.online";
        internal const string LINK_GET_HOST = "http://127.0.0.1/mod/server_extra.php";
        internal const string RMS_NRLINK = "NRlink_dev";
        internal const string RMS_LINK_KEY = "dynamic_linkweb_dev";
#endif
    }
}
