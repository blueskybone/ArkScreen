# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# Retrofit services and Jackson DTOs are inspected through annotations and reflection.
-keep interface com.blueskybone.arkscreen.data.network.ApiService { *; }
-keep class com.blueskybone.arkscreen.data.network.model.** { *; }
# Jackson also deserializes models outside the network package.
-keep class com.blueskybone.arkscreen.data.resource.model.** { *; }
-keep class com.blueskybone.arkscreen.data.gacha.GachaBackupCodec$ExportBundle { *; }
-keep class com.blueskybone.arkscreen.domain.model.gacha.Record { *; }
-keep class com.blueskybone.arkscreen.domain.model.license.OpenSourceLibrary { *; }
-keep class kotlin.Metadata { *; }
-keepattributes Signature,InnerClasses,EnclosingMethod
-keepattributes RuntimeVisibleAnnotations,RuntimeInvisibleAnnotations,AnnotationDefault
-keepattributes RuntimeVisibleParameterAnnotations,RuntimeInvisibleParameterAnnotations,MethodParameters

# Jackson's reified readValue captures its target type in an anonymous subclass.
# Full-mode R8 must retain both ends of this generic superclass relationship.
-keep,allowoptimization,allowobfuscation class com.fasterxml.jackson.core.type.TypeReference { *; }
-keep,allowoptimization,allowobfuscation class * extends com.fasterxml.jackson.core.type.TypeReference

# Retrofit 2.9.0's bundled rules predate the R8 full-mode rules for suspend
# services. Retrofit reads Continuation<Response<T>> from generic signatures.
-keep,allowoptimization,allowshrinking,allowobfuscation class kotlin.coroutines.Continuation
-keep,allowoptimization,allowshrinking,allowobfuscation class retrofit2.Response

# JNI exports use the fully-qualified ImageProcessor class and method names.
-keep class com.blueskybone.arkscreen.platform.recruit.ocr.ImageProcessor { *; }
