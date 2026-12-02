# JNI uses the exact Java class and method names. Preserve JNI entry points in the unified Release APK.
-keep class fr.bloquepub.app.MultiTcp { native <methods>; }
