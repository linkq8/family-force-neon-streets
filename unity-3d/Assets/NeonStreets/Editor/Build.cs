using System;
using System.IO;
using UnityEditor;
using UnityEditor.Build;
using UnityEditor.Build.Reporting;
using UnityEngine;

namespace NeonStreets.EditorTools
{
    /// <summary>Repeatable test builds, from the menu or from the command line with
    /// -executeMethod NeonStreets.EditorTools.Build.Android or .IPhone.
    /// Output goes to unity-3d/Builds, which Git ignores.</summary>
    public static class Build
    {
        const string Scene = "Assets/NeonStreets/Scenes/Stage1.unity";

        [MenuItem("Neon Streets/Build Android APK")]
        public static void Android()
        {
            PlayerSettings.SetScriptingBackend(NamedBuildTarget.Android, ScriptingImplementation.IL2CPP);
            PlayerSettings.Android.targetArchitectures = AndroidArchitecture.ARM64;
            EditorUserBuildSettings.buildAppBundle = false;
            Run(BuildTarget.Android, BuildTargetGroup.Android, "Builds/Android/NeonStreets3D-" + PlayerSettings.bundleVersion + ".apk");
        }

        /// <summary>Writes an Xcode project. Signing stays on the Mac: set NEON_APPLE_TEAM to a team
        /// id, or pick the team in Xcode. Nothing about the account is stored in the repository.</summary>
        [MenuItem("Neon Streets/Build iPhone (Xcode project)")]
        public static void IPhone()
        {
            string before = PlayerSettings.iOS.appleDeveloperTeamID, team = Environment.GetEnvironmentVariable("NEON_APPLE_TEAM");
            bool automatic = PlayerSettings.iOS.appleEnableAutomaticSigning;
            try
            {
                PlayerSettings.iOS.appleEnableAutomaticSigning = true;
                if (!string.IsNullOrEmpty(team)) PlayerSettings.iOS.appleDeveloperTeamID = team;
                Run(BuildTarget.iOS, BuildTargetGroup.iOS, "Builds/iPhone");
            }
            finally
            {
                PlayerSettings.iOS.appleDeveloperTeamID = before; PlayerSettings.iOS.appleEnableAutomaticSigning = automatic;
                AssetDatabase.SaveAssets();
            }
        }

        static void Run(BuildTarget target, BuildTargetGroup group, string path)
        {
            if (!BuildPipeline.IsBuildTargetSupported(group, target))
                throw new BuildFailedException(target + " support is not installed. Add it to this editor in Unity Hub.");
            Directory.CreateDirectory(Path.GetDirectoryName(path));
            var report = BuildPipeline.BuildPlayer(new BuildPlayerOptions
            {
                scenes = new[] { Scene }, locationPathName = path, target = target, targetGroup = group, options = BuildOptions.None
            });
            if (report.summary.result != BuildResult.Succeeded)
                throw new BuildFailedException(target + " build " + report.summary.result + ": " + report.summary.totalErrors + " errors");
            Debug.Log("NEON BUILD OK " + path + " " + report.summary.totalSize / 1048576 + " MB in " + report.summary.totalTime);
        }
    }
}
