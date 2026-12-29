# Keep kotlinx.serialization companions and generated serializers safe under R8.
-keepclassmembers class * {
    public static ** Companion;
}
-keep,allowobfuscation,allowshrinking interface kotlinx.serialization.KSerializer
-keepclassmembers class io.github.yada912.yeahear.core.**$$serializer {
    *;
}
-keepattributes *Annotation*, InnerClasses

# Keep Media3 playback service entry point for system media controller binding.
-keep public class io.github.yada912.yeahear.engine.playback.YeaHearPlaybackService {
    public <init>();
}
