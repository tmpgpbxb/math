# R8 tight rules for 狗屁数学 v3.3 (anti-decompile)
# Manifest components: keep class name + no-arg constructor. Lifecycle/callback overrides are
# automatically kept by R8 because library (framework) method names cannot be renamed.
-keep class com.gpbxbxh.math.MainActivity { <init>(); }
-keep class com.gpbxbxh.math.BankActivity { <init>(); }
-keep class com.gpbxbxh.math.ExamActivity { <init>(); }
-keep class com.gpbxbxh.math.ExercisesActivity { <init>(); }
-keep class com.gpbxbxh.math.KnowledgeActivity { <init>(); }
-keep class com.gpbxbxh.math.PdfActivity { <init>(); }
-keep class com.gpbxbxh.math.VideoActivity { <init>(); }
-keep class com.gpbxbxh.math.SettingsActivity { <init>(); }
-keep class com.gpbxbxh.math.VariantActivity { <init>(); }
# Service is started explicitly and uses static state from other classes.
-keep class com.gpbxbxh.math.DownloadService { *; }
# JNI entry points (names must match Java_com_gpbxbxh_math_* symbols in libgpbxbnative.so).
-keep class com.gpbxbxh.math.NativeKey { *; }
-keep class com.gpbxbxh.math.NativeGuard { *; }
-keepclasseswithmembers class * { native <methods>; }
# Resources.
-keep class com.gpbxbxh.math.R { *; }
-keep class com.gpbxbxh.math.R$* { *; }
# Aggressive obfuscation: flatten packages, allow access modification, confusing dictionary,
# drop debug metadata (no InnerClasses/Signature/LineNumberTable).
-repackageclasses 'x'
-allowaccessmodification
-obfuscationdictionary proguard-dict.txt
-classobfuscationdictionary proguard-dict.txt
-dontwarn android.**
-dontwarn org.json.**