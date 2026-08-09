# Retrofit resolves endpoint annotations and generic response types at runtime.
-keepattributes Signature,InnerClasses,EnclosingMethod
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,AnnotationDefault

# Crashlytics uses these attributes with the exact R8 mapping to report useful
# source file and line information for minified release crashes.
-keepattributes SourceFile,LineNumberTable

# Gson reflectively creates the network DTOs. Keep each DTO class alive and
# unoptimized while still allowing its class name to be obfuscated.
-keep,allowobfuscation class com.thinking.orderapplication.data.remote.dto.**

# These DTOs currently rely on source field names as their JSON names. Retain
# the fields and their names independently of class-name obfuscation.
-keepclassmembers class com.thinking.orderapplication.data.remote.dto.** {
    <fields>;
}
