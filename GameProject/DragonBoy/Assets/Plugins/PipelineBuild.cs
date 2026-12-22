#if UNITY_EDITOR
using System;
using System.Collections.Generic;
using System.IO;
using System.Linq;
using Mono.Cecil;
using Mono.Cecil.Cil;
using UnityEditor;
using UnityEditor.Build;
using UnityEditor.Build.Reporting;
using UnityEngine;
using MethodAttributes = Mono.Cecil.MethodAttributes;
using ParameterAttributes = Mono.Cecil.ParameterAttributes;

/// <summary>
/// Static IL Weaver thay thế hoàn toàn MonoHook ở bản Player build (PC / Android IL2CPP & Mono / iOS IL2CPP).
/// - Đọc toàn bộ danh sách hook khai báo trong Mod.GameEventHook.InstallAll().
/// - Chuyển thân IL gốc sang method clone internal (<Name>__orig_<idx>) trên chính DeclaringType.
/// - Ghi lại thân originalProxyMethod thành lệnh `call origClone` trực tiếp (không đệ quy).
/// - Ghi lại thân targetMethod thành lệnh `call hookMethod` trực tiếp.
/// - Xóa thân InstallAll() thành `ret`.
/// </summary>
public class PipelineBuild : IPostBuildPlayerScriptDLLs
{
    public int callbackOrder => 0;

    private struct HookEntry
    {
        public MethodDefinition Target;
        public MethodDefinition Hook;
        public MethodDefinition OriginalProxy;
    }

    public void OnPostBuildPlayerScriptDLLs(BuildReport report)
    {
        if (!BuildPipeline.isBuildingPlayer || EditorApplication.isPlayingOrWillChangePlaymode)
            return;

        string path = FindAssemblyCSharpPath(report);
        if (string.IsNullOrEmpty(path) || !File.Exists(path))
            throw new BuildFailedException("[StaticILWeaver] Could not locate Assembly-CSharp.dll for static weaving.");

        EditorApplication.LockReloadAssemblies();
        try
        {
            int wovenCount = WeaveHooks(path);
            if (wovenCount <= 0)
                throw new BuildFailedException("[StaticILWeaver] Woven 0 hooks from Mod.GameEventHook.InstallAll()!");
            Debug.Log($"[StaticILWeaver] Woven {wovenCount} hooks into {path} (target={report.summary.platform})");
        }
        finally
        {
            EditorApplication.UnlockReloadAssemblies();
        }
    }

    private static string FindAssemblyCSharpPath(BuildReport report)
    {
        string projectRoot = Path.GetDirectoryName(Application.dataPath);
        string[] candidates =
        {
            Path.Combine(projectRoot, "Temp", "StagingArea", "Data", "Managed", "Assembly-CSharp.dll"),
            Path.Combine(projectRoot, "Library", "PlayerScriptAssemblies", "Assembly-CSharp.dll"),
        };

        foreach (string candidate in candidates)
        {
            if (File.Exists(candidate))
                return candidate;
        }

        if (report != null)
        {
            foreach (var file in report.GetFiles())
            {
                if (string.Equals(Path.GetFileName(file.path), "Assembly-CSharp.dll", StringComparison.OrdinalIgnoreCase)
                    && File.Exists(file.path))
                {
                    return file.path;
                }
            }
        }

        string tempDir = Path.Combine(projectRoot, "Temp");
        if (Directory.Exists(tempDir))
        {
            string found = Directory.GetFiles(tempDir, "Assembly-CSharp.dll", SearchOption.AllDirectories).FirstOrDefault();
            if (!string.IsNullOrEmpty(found))
                return found;
        }

        return null;
    }

    private static int WeaveHooks(string assemblyCSharpPath)
    {
        byte[] data = File.ReadAllBytes(assemblyCSharpPath);
        var resolver = new DefaultAssemblyResolver();
        resolver.AddSearchDirectory(Path.GetDirectoryName(assemblyCSharpPath));

        string projectRoot = Path.GetDirectoryName(Application.dataPath);
        string playerAsmDir = Path.Combine(projectRoot, "Library", "PlayerScriptAssemblies");
        if (Directory.Exists(playerAsmDir))
            resolver.AddSearchDirectory(playerAsmDir);

        var readerParams = new ReaderParameters
        {
            AssemblyResolver = resolver,
            ReadSymbols = false
        };

        using var assemblyCSharp = AssemblyDefinition.ReadAssembly(new MemoryStream(data), readerParams);
        ModuleDefinition module = assemblyCSharp.MainModule;
        TypeDefinition gameEventHook = module.GetType("Mod.GameEventHook");
        if (gameEventHook == null)
            throw new BuildFailedException("[StaticILWeaver] Type Mod.GameEventHook not found.");

        MethodDefinition installAll = gameEventHook.Methods.FirstOrDefault(m => m.Name == "InstallAll");
        if (installAll == null || !installAll.HasBody)
            throw new BuildFailedException("[StaticILWeaver] Method Mod.GameEventHook.InstallAll() not found.");

        MethodDefinition tryInstall3 = gameEventHook.Methods.First(m => m.Name == "TryInstallHook" && m.GenericParameters.Count == 2 && m.Parameters.Count == 3);
        MethodDefinition tryInstall2 = gameEventHook.Methods.First(m => m.Name == "TryInstallHook" && m.GenericParameters.Count == 2 && m.Parameters.Count == 2);

        List<HookEntry> hooks = new List<HookEntry>();
        List<MethodDefinition> pendingMethods = new List<MethodDefinition>();
        var seenTargets = new HashSet<string>();

        var insList = installAll.Body.Instructions;
        for (int i = 0; i < insList.Count; i++)
        {
            Instruction ins = insList[i];
            if (ins.OpCode == OpCodes.Ldftn && ins.Operand is MethodReference ldftnRef)
            {
                MethodDefinition resolved = ldftnRef.Resolve();
                if (resolved == null)
                    throw new BuildFailedException($"[StaticILWeaver] Failed to resolve ldftn method: {ldftnRef.FullName}");
                pendingMethods.Add(resolved);
            }
            else if (ins.OpCode == OpCodes.Ldvirtftn && ins.Operand is MethodReference virtRef)
            {
                MethodDefinition resolved = null;
                if (i >= 2 && insList[i - 1].OpCode == OpCodes.Dup && IsLdloc(insList[i - 2]))
                {
                    VariableDefinition local = installAll.Body.Variables[GetLdlocIndex(insList[i - 2])];
                    TypeDefinition concreteType = local.VariableType.Resolve();
                    resolved = FindMethodMatchingSignature(concreteType, virtRef);
                }
                if (resolved == null)
                    resolved = virtRef.Resolve();
                if (resolved == null)
                    throw new BuildFailedException($"[StaticILWeaver] Failed to resolve ldvirtftn method: {virtRef.FullName}");
                pendingMethods.Add(resolved);
            }
            else if (ins.OpCode == OpCodes.Call && ins.Operand is MethodSpecification spec)
            {
                MethodDefinition calledDef = spec.Resolve();
                if (calledDef == tryInstall3)
                {
                    if (pendingMethods.Count != 3)
                        throw new BuildFailedException($"[StaticILWeaver] Expected 3 methods for TryInstallHook<,>(3), got {pendingMethods.Count} at IL_{ins.Offset:X4}.");
                    var entry = new HookEntry
                    {
                        Target = pendingMethods[0],
                        Hook = pendingMethods[1],
                        OriginalProxy = pendingMethods[2]
                    };
                    if (!seenTargets.Add(entry.Target.FullName))
                        throw new BuildFailedException($"[StaticILWeaver] Duplicate hook target: {entry.Target.FullName}");
                    hooks.Add(entry);
                    pendingMethods.Clear();
                }
                else if (calledDef == tryInstall2)
                {
                    if (pendingMethods.Count != 2)
                        throw new BuildFailedException($"[StaticILWeaver] Expected 2 methods for TryInstallHook<,>(2), got {pendingMethods.Count} at IL_{ins.Offset:X4}.");
                    var entry = new HookEntry
                    {
                        Target = pendingMethods[0],
                        Hook = pendingMethods[1],
                        OriginalProxy = null
                    };
                    if (!seenTargets.Add(entry.Target.FullName))
                        throw new BuildFailedException($"[StaticILWeaver] Duplicate hook target: {entry.Target.FullName}");
                    hooks.Add(entry);
                    pendingMethods.Clear();
                }
            }
        }

        if (pendingMethods.Count != 0)
            throw new BuildFailedException($"[StaticILWeaver] Unconsumed method pointers left in InstallAll(): {pendingMethods.Count}");

        for (int idx = 0; idx < hooks.Count; idx++)
        {
            WeaveSingleHook(hooks[idx], idx);
        }

        // Clear InstallAll() body so runtime does zero work
        installAll.Body.Variables.Clear();
        installAll.Body.ExceptionHandlers.Clear();
        installAll.Body.Instructions.Clear();
        installAll.Body.InitLocals = false;
        installAll.Body.Instructions.Add(Instruction.Create(OpCodes.Ret));

        string tempOut = assemblyCSharpPath + ".woven.tmp";
        assemblyCSharp.Write(tempOut, new WriterParameters { WriteSymbols = false });
        assemblyCSharp.Dispose();

        File.Copy(tempOut, assemblyCSharpPath, true);
        File.Delete(tempOut);

        return hooks.Count;
    }

    private static void WeaveSingleHook(HookEntry entry, int index)
    {
        MethodDefinition target = entry.Target;
        MethodDefinition hook = entry.Hook;
        MethodDefinition origProxy = entry.OriginalProxy;

        if (!target.HasBody)
            throw new BuildFailedException($"[StaticILWeaver] Target method has no body: {target.FullName}");

        if (origProxy != null)
        {
            // Clone target signature onto DeclaringType as an internal method holding original IL body
            MethodAttributes attrs = MethodAttributes.Assembly | MethodAttributes.HideBySig;
            if (target.IsStatic)
                attrs |= MethodAttributes.Static;

            string cloneName = $"{target.Name}__orig_{index}";
            MethodDefinition origClone = new MethodDefinition(cloneName, attrs, target.ReturnType);
            origClone.HasThis = target.HasThis;
            origClone.ExplicitThis = target.ExplicitThis;
            origClone.CallingConvention = target.CallingConvention;

            foreach (ParameterDefinition p in target.Parameters)
            {
                origClone.Parameters.Add(new ParameterDefinition(p.Name, p.Attributes, p.ParameterType));
            }

            // Move original body (locals, instructions, exception handlers) to origClone
            origClone.Body.InitLocals = target.Body.InitLocals;
            origClone.Body.MaxStackSize = target.Body.MaxStackSize;

            foreach (VariableDefinition v in target.Body.Variables)
                origClone.Body.Variables.Add(v);
            foreach (Instruction instr in target.Body.Instructions)
            {
                if (instr.Operand is ParameterDefinition pd)
                {
                    if (pd == target.Body.ThisParameter)
                        instr.Operand = origClone.Body.ThisParameter;
                    else
                        instr.Operand = origClone.Parameters[pd.Index];
                }
                origClone.Body.Instructions.Add(instr);
            }
            foreach (ExceptionHandler eh in target.Body.ExceptionHandlers)
                origClone.Body.ExceptionHandlers.Add(eh);

            target.DeclaringType.Methods.Add(origClone);

            // Rewrite originalProxyMethod body: forward all args directly to origClone via Call (non-virtual!)
            origProxy.Body.Variables.Clear();
            origProxy.Body.ExceptionHandlers.Clear();
            origProxy.Body.Instructions.Clear();
            origProxy.Body.InitLocals = false;
            ILProcessor proxyIl = origProxy.Body.GetILProcessor();
            int proxyArgCount = origProxy.Parameters.Count; // static method: param 0 is _this if instance target
            for (int a = 0; a < proxyArgCount; a++)
                proxyIl.Append(CreateLdarg(origProxy, a));
            proxyIl.Append(proxyIl.Create(OpCodes.Call, origClone));
            proxyIl.Append(proxyIl.Create(OpCodes.Ret));
        }

        // Rewrite targetMethod body: forward all args (including `this` if instance) to static hookMethod
        target.Body.Variables.Clear();
        target.Body.ExceptionHandlers.Clear();
        target.Body.Instructions.Clear();
        target.Body.InitLocals = false;
        ILProcessor targetIl = target.Body.GetILProcessor();
        int totalArgs = (target.IsStatic ? 0 : 1) + target.Parameters.Count;
        for (int a = 0; a < totalArgs; a++)
            targetIl.Append(CreateLdarg(target, a));
        targetIl.Append(targetIl.Create(OpCodes.Call, hook));
        targetIl.Append(targetIl.Create(OpCodes.Ret));
    }

    private static MethodDefinition FindMethodMatchingSignature(TypeDefinition startType, MethodReference targetRef)
    {
        for (TypeDefinition t = startType; t != null; t = t.BaseType?.Resolve())
        {
            foreach (MethodDefinition m in t.Methods)
            {
                if (m.Name != targetRef.Name || m.Parameters.Count != targetRef.Parameters.Count)
                    continue;
                bool match = true;
                for (int p = 0; p < m.Parameters.Count; p++)
                {
                    if (m.Parameters[p].ParameterType.FullName != targetRef.Parameters[p].ParameterType.FullName)
                    {
                        match = false;
                        break;
                    }
                }
                if (match)
                    return m;
            }
        }
        return null;
    }

    private static bool IsLdloc(Instruction instruction) =>
        instruction.OpCode == OpCodes.Ldloc ||
        instruction.OpCode == OpCodes.Ldloc_0 ||
        instruction.OpCode == OpCodes.Ldloc_1 ||
        instruction.OpCode == OpCodes.Ldloc_2 ||
        instruction.OpCode == OpCodes.Ldloc_3 ||
        instruction.OpCode == OpCodes.Ldloc_S;

    private static int GetLdlocIndex(Instruction instruction)
    {
        return instruction.OpCode.Code switch
        {
            Code.Ldloc_0 => 0,
            Code.Ldloc_1 => 1,
            Code.Ldloc_2 => 2,
            Code.Ldloc_3 => 3,
            _ => ((VariableReference)instruction.Operand).Index
        };
    }

    private static Instruction CreateLdarg(MethodDefinition method, int index)
    {
        if (index == 0) return Instruction.Create(OpCodes.Ldarg_0);
        if (index == 1) return Instruction.Create(OpCodes.Ldarg_1);
        if (index == 2) return Instruction.Create(OpCodes.Ldarg_2);
        if (index == 3) return Instruction.Create(OpCodes.Ldarg_3);
        int paramIdx = method.IsStatic ? index : index - 1;
        ParameterDefinition param = method.Parameters[paramIdx];
        return index <= 255
            ? Instruction.Create(OpCodes.Ldarg_S, param)
            : Instruction.Create(OpCodes.Ldarg, param);
    }
}
#endif
