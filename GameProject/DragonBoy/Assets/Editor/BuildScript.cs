
using System;
using System.Collections.Generic;
using System.IO;
using System.Linq;
using System.Runtime.InteropServices;
using UnityEditor;
using UnityEditor.Build;
using UnityEditor.Build.Reporting;

namespace UnityBuilderAction
{
    public static class BuildScript
    {
        private static readonly string Eol = Environment.NewLine;

        private static readonly string[] Secrets =
            {"androidKeystorePass", "androidKeyaliasName", "androidKeyaliasPass"};

        public static void Build() => BuildInternal(false, false);

        public static void BuildProd() => BuildInternal(true, false);

        public static void BuildProdBossCombo() => BuildInternal(true, true);

        private static void BuildInternal(bool forceProd, bool forceBossCombo)
        {
#if UNITY_STANDALONE_WIN
            UnityEditor.WindowsStandalone.UserBuildSettings.copyPDBFiles = true;
#endif
            // Gather values from args
            Dictionary<string, string> options = GetValidatedOptions();
            var buildTarget = Enum.Parse<BuildTarget>(options["buildTarget"]);

#if UNITY_2023
            OSArchitecture osArchitecture = 0;
            if (options.ContainsKey("architecture"))
                osArchitecture = Enum.Parse<OSArchitecture>(options["architecture"]);
            BuildTargetGroup buildTargetGroup = 0;
#endif
            ScriptingImplementation scriptingBackend;
            if (options.TryGetValue("scriptingBackend", out string backendStr) && !string.IsNullOrEmpty(backendStr))
            {
                scriptingBackend = Enum.Parse<ScriptingImplementation>(backendStr);
            }
            else
            {
                scriptingBackend = (buildTarget == BuildTarget.iOS || buildTarget == BuildTarget.Android)
                    ? ScriptingImplementation.IL2CPP
                    : ScriptingImplementation.Mono2x;
            }
            PlayerSettings.SetScriptingBackend(NamedBuildTarget.FromBuildTargetGroup(ConvertBuildTarget(buildTarget)), scriptingBackend);

            // Apply build target
            switch (buildTarget)
            {
                case BuildTarget.Android:
                {
                    PlayerSettings.SetUseDefaultGraphicsAPIs(BuildTarget.Android, false);
                    PlayerSettings.SetGraphicsAPIs(BuildTarget.Android, new[]
                    {
                        UnityEngine.Rendering.GraphicsDeviceType.OpenGLES3,
                        UnityEngine.Rendering.GraphicsDeviceType.Vulkan
                    });
                    if (options.TryGetValue("buildVersion", out string buildVersion) && !string.IsNullOrEmpty(buildVersion))
                        PlayerSettings.bundleVersion = buildVersion;
                    if (options.TryGetValue("androidVersionCode", out string versionCodeStr) && int.TryParse(versionCodeStr, out int versionCode))
                        PlayerSettings.Android.bundleVersionCode = versionCode;
                    EditorUserBuildSettings.buildAppBundle = options["customBuildPath"].EndsWith(".aab");
                    if (options.TryGetValue("androidKeystoreName", out string keystoreName) &&
                        !string.IsNullOrEmpty(keystoreName))
                    {
                        PlayerSettings.Android.useCustomKeystore = true;
                        PlayerSettings.Android.keystoreName = keystoreName;
                    }
                    else
                    {
                        PlayerSettings.Android.useCustomKeystore = false;
                    }
                    if (options.TryGetValue("androidKeystorePass", out string keystorePass) &&
                        !string.IsNullOrEmpty(keystorePass))
                        PlayerSettings.Android.keystorePass = keystorePass;
                    if (options.TryGetValue("androidKeyaliasName", out string keyaliasName) &&
                        !string.IsNullOrEmpty(keyaliasName))
                        PlayerSettings.Android.keyaliasName = keyaliasName;
                    if (options.TryGetValue("androidKeyaliasPass", out string keyaliasPass) &&
                        !string.IsNullOrEmpty(keyaliasPass))
                        PlayerSettings.Android.keyaliasPass = keyaliasPass;
                    if (options.TryGetValue("androidTargetSdkVersion", out string androidTargetSdkVersion) &&
                        !string.IsNullOrEmpty(androidTargetSdkVersion))
                    {
                        var targetSdkVersion = AndroidSdkVersions.AndroidApiLevelAuto;
                        try
                        {
                            targetSdkVersion =
                                (AndroidSdkVersions)Enum.Parse(typeof(AndroidSdkVersions), androidTargetSdkVersion);
                        }
                        catch
                        {
                            UnityEngine.Debug.Log("Failed to parse androidTargetSdkVersion! Fallback to AndroidApiLevelAuto");
                        }

                        PlayerSettings.Android.targetSdkVersion = targetSdkVersion;
                    }

                    break;
                }
                case BuildTarget.iOS:
                {
                    PlayerSettings.iOS.appleEnableAutomaticSigning = false;
                    break;
                }
                case BuildTarget.StandaloneOSX:
                    PlayerSettings.SetScriptingBackend(NamedBuildTarget.Standalone, ScriptingImplementation.Mono2x);
                    break;
            }
#if UNITY_2023 && UNITY_STANDALONE_WIN
            // ARM64
            if (buildTarget == BuildTarget.StandaloneWindows || buildTarget == BuildTarget.StandaloneWindows64)
            {
                if (osArchitecture == OSArchitecture.ARM64)
                    UnityEditor.WindowsStandalone.UserBuildSettings.architecture = osArchitecture;
                else if (buildTarget == BuildTarget.StandaloneWindows64)
                    UnityEditor.WindowsStandalone.UserBuildSettings.architecture = OSArchitecture.x64;
                else if (buildTarget == BuildTarget.StandaloneWindows)
                    UnityEditor.WindowsStandalone.UserBuildSettings.architecture = OSArchitecture.x86;
                buildTargetGroup = BuildTargetGroup.Standalone;
            }
#endif
            // Determine subtarget
            int buildSubtarget = 0;
#if UNITY_2021_2_OR_NEWER
            if (!options.TryGetValue("standaloneBuildSubtarget", out var subtargetValue) || !Enum.TryParse(subtargetValue, out StandaloneBuildSubtarget buildSubtargetValue))
            {
                buildSubtargetValue = default;
            }
            buildSubtarget = (int)buildSubtargetValue;
#endif

            bool isProdBuild = forceProd || options.ContainsKey("prodBuild");
            bool enableBossCombo = forceBossCombo || options.ContainsKey("bossCombo");
            Console.WriteLine($"Endpoint profile: {(isProdBuild ? "PRODUCTION (PROD_BUILD)" : "LOCAL DEV (127.0.0.1:14445)")}");
            Console.WriteLine($"BossCombo variant: {(enableBossCombo ? "ENABLE_BOSS_COMBO" : "STANDARD")}");

// Custom build
#if UNITY_2023
            Build(buildTarget, buildTargetGroup, buildSubtarget, options["customBuildPath"], options["customBuildName"], isProdBuild, enableBossCombo);
#else
            Build(buildTarget, buildSubtarget, options["customBuildPath"], options["customBuildName"], isProdBuild, enableBossCombo);
#endif
        }

        private static Dictionary<string, string> GetValidatedOptions()
        {
            ParseCommandLineArguments(out Dictionary<string, string> validatedOptions);

            if (!validatedOptions.TryGetValue("projectPath", out string _))
            {
                Console.WriteLine("Missing argument -projectPath");
                EditorApplication.Exit(110);
            }

            if (!validatedOptions.TryGetValue("buildTarget", out string buildTarget))
            {
                Console.WriteLine("Missing argument -buildTarget");
                EditorApplication.Exit(120);
            }

            if (!Enum.IsDefined(typeof(BuildTarget), buildTarget ?? string.Empty))
            {
                Console.WriteLine($"{buildTarget} is not a defined {nameof(BuildTarget)}");
                EditorApplication.Exit(121);
            }

            if (!validatedOptions.TryGetValue("customBuildPath", out string _))
            {
                Console.WriteLine("Missing argument -customBuildPath");
                EditorApplication.Exit(130);
            }

            const string defaultCustomBuildName = "TestBuild";
            if (!validatedOptions.TryGetValue("customBuildName", out string customBuildName))
            {
                Console.WriteLine($"Missing argument -customBuildName, defaulting to {defaultCustomBuildName}.");
                validatedOptions.Add("customBuildName", defaultCustomBuildName);
            }
            else if (customBuildName == "")
            {
                Console.WriteLine($"Invalid argument -customBuildName, defaulting to {defaultCustomBuildName}.");
                validatedOptions.Add("customBuildName", defaultCustomBuildName);
            }

            return validatedOptions;
        }

        private static void ParseCommandLineArguments(out Dictionary<string, string> providedArguments)
        {
            providedArguments = new Dictionary<string, string>();
            string[] args = Environment.GetCommandLineArgs();

            Console.WriteLine(
                $"{Eol}" +
                $"###########################{Eol}" +
                $"#    Parsing settings     #{Eol}" +
                $"###########################{Eol}" +
                $"{Eol}"
            );

            // Extract flags with optional values
            for (int current = 0, next = 1; current < args.Length; current++, next++)
            {
                // Parse flag
                bool isFlag = args[current].StartsWith("-");
                if (!isFlag) continue;
                string flag = args[current].TrimStart('-');

                // Parse optional value
                bool flagHasValue = next < args.Length && !args[next].StartsWith("-");
                string value = flagHasValue ? args[next].TrimStart('-') : "";
                bool secret = Secrets.Contains(flag);
                string displayValue = secret ? "*HIDDEN*" : "\"" + value + "\"";

                // Assign (overwrite on duplicate flags passed by game-ci/Unity)
                Console.WriteLine($"Found flag \"{flag}\" with value {displayValue}.");
                providedArguments[flag] = value;
            }
        }

#if UNITY_2023
        private static void Build(BuildTarget buildTarget, BuildTargetGroup buildTargetGroup, int buildSubtarget, string filePath, string customBuildName, bool isProdBuild, bool enableBossCombo)
#else 
        private static void Build(BuildTarget buildTarget, int buildSubtarget, string filePath, string customBuildName, bool isProdBuild, bool enableBossCombo)
#endif
        {
            if (buildTarget == BuildTarget.StandaloneWindows64 || buildTarget == BuildTarget.StandaloneWindows)
            {
                if (!filePath.EndsWith(".exe", StringComparison.OrdinalIgnoreCase))
                    filePath = Path.Combine(filePath, customBuildName + ".exe");
            }
            else if (buildTarget == BuildTarget.Android)
            {
                if (!filePath.EndsWith(".apk", StringComparison.OrdinalIgnoreCase) &&
                    !filePath.EndsWith(".aab", StringComparison.OrdinalIgnoreCase))
                    filePath = Path.Combine(filePath, customBuildName + ".apk");
            }

            if (buildTarget == BuildTarget.iOS)
            {
                if (!Directory.Exists(filePath))
                    Directory.CreateDirectory(filePath);
            }
            else
            {
                string parentDir = Path.GetDirectoryName(filePath);
                if (!string.IsNullOrEmpty(parentDir) && !Directory.Exists(parentDir))
                    Directory.CreateDirectory(parentDir);
            }

            string[] scenes = EditorBuildSettings.scenes.Where(scene => scene.enabled).Select(s => s.path).ToArray();
            var extraDefines = new List<string>();
            if (isProdBuild)
                extraDefines.Add("PROD_BUILD");
            if (enableBossCombo)
                extraDefines.Add("ENABLE_BOSS_COMBO");
            var buildPlayerOptions = new BuildPlayerOptions
            {
                scenes = scenes,
                target = buildTarget,
                locationPathName = filePath,
                //                options = UnityEditor.BuildOptions.Development
#if UNITY_2021_2_OR_NEWER
                subtarget = buildSubtarget,
                extraScriptingDefines = extraDefines.ToArray()
#endif
            };
#if UNITY_2023
            //targetGroup = BuildPipeline.GetBuildTargetGroup(buildTarget),
            if (buildTargetGroup > 0)
                buildPlayerOptions.targetGroup = buildTargetGroup;
#endif
            BuildSummary buildSummary = BuildPipeline.BuildPlayer(buildPlayerOptions).summary;
            if (buildTarget == BuildTarget.iOS && buildSummary.result == BuildResult.Succeeded)
                PatchIOSInfoPlist(filePath);
            ReportSummary(buildSummary);
            ExitWithResult(buildSummary.result);
        }

        private static void PatchIOSInfoPlist(string xcodePath)
        {
            try
            {
                string plistPath = Path.Combine(xcodePath, "Info.plist");
                if (!File.Exists(plistPath))
                    return;
                string text = File.ReadAllText(plistPath);
                if (text.Contains("NSAppTransportSecurity"))
                    return;
                int insertIdx = text.LastIndexOf("</dict>", StringComparison.Ordinal);
                if (insertIdx < 0)
                    return;
                const string atsBlock =
                    "\t<key>NSAppTransportSecurity</key>\n" +
                    "\t<dict>\n" +
                    "\t\t<key>NSAllowsArbitraryLoads</key>\n" +
                    "\t\t<true/>\n" +
                    "\t</dict>\n";
                File.WriteAllText(plistPath, text.Insert(insertIdx, atsBlock));
                Console.WriteLine("Patched iOS Info.plist with NSAppTransportSecurity.");
            }
            catch (Exception ex)
            {
                Console.WriteLine($"Warning: failed to patch Info.plist: {ex.Message}");
            }
        }

        private static void ReportSummary(BuildSummary summary)
        {
            Console.WriteLine(
                $"{Eol}" +
                $"###########################{Eol}" +
                $"#      Build results      #{Eol}" +
                $"###########################{Eol}" +
                $"{Eol}" +
                $"Duration: {summary.totalTime}{Eol}" +
                $"Warnings: {summary.totalWarnings}{Eol}" +
                $"Errors: {summary.totalErrors}{Eol}" +
                $"Size: {summary.totalSize} bytes{Eol}" +
                $"{Eol}"
            );
        }

        private static void ExitWithResult(BuildResult result)
        {
            switch (result)
            {
                case BuildResult.Succeeded:
                    Console.WriteLine("Build succeeded!");
                    EditorApplication.Exit(0);
                    break;
                case BuildResult.Failed:
                    Console.WriteLine("Build failed!");
                    EditorApplication.Exit(101);
                    break;
                case BuildResult.Cancelled:
                    Console.WriteLine("Build cancelled!");
                    EditorApplication.Exit(102);
                    break;
                case BuildResult.Unknown:
                default:
                    Console.WriteLine("Build result is unknown!");
                    EditorApplication.Exit(103);
                    break;
            }
        }

#pragma warning disable 618
        static BuildTargetGroup ConvertBuildTarget(BuildTarget buildTarget)
        {
            switch (buildTarget)
            {
                case BuildTarget.StandaloneOSX:
                    return BuildTargetGroup.Standalone;
                case BuildTarget.iOS:
                    return BuildTargetGroup.iOS;
                case BuildTarget.StandaloneWindows:
                case BuildTarget.StandaloneLinux:
                case BuildTarget.StandaloneWindows64:
                case BuildTarget.StandaloneLinux64:
                case BuildTarget.StandaloneLinuxUniversal:
                    return BuildTargetGroup.Standalone;
                case BuildTarget.Android:
                    return BuildTargetGroup.Android;
                case BuildTarget.WebGL:
                    return BuildTargetGroup.WebGL;
                case BuildTarget.WSAPlayer:
                    return BuildTargetGroup.WSA;
                case BuildTarget.Tizen:
                    return BuildTargetGroup.Tizen;
                case BuildTarget.PSP2:
                    return BuildTargetGroup.PSP2;
                case BuildTarget.PS4:
                    return BuildTargetGroup.PS4;
                case BuildTarget.PSM:
                    return BuildTargetGroup.PSM;
                case BuildTarget.XboxOne:
                    return BuildTargetGroup.XboxOne;
                case BuildTarget.N3DS:
                    return BuildTargetGroup.N3DS;
                case BuildTarget.WiiU:
                    return BuildTargetGroup.WiiU;
                case BuildTarget.tvOS:
                    return BuildTargetGroup.tvOS;
                case BuildTarget.Switch:
                    return BuildTargetGroup.Switch;
                case BuildTarget.NoTarget:
                default:
                    return BuildTargetGroup.Standalone;
            }
        }
#pragma warning restore 618
    }
}