# Preserve source file and line numbers for Google Play Console deobfuscation
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep Room database, DAOs, and entities
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Keep Android Application & Activity entry points
-keep class com.devekene.neonsnake.SlitherApplication { *; }
-keep class com.devekene.neonsnake.MainActivity { *; }

# Keep XML-inflated Google Mobile Ads views; the SDK bundles its own consumer R8 rules
-keep class com.google.android.gms.ads.nativead.NativeAdView {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
}
-keep class com.google.android.gms.ads.nativead.MediaView {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
}

