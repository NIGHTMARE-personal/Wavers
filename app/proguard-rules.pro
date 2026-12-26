# Keep readable stack traces for on-device crash reports & Play Console symbolication
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Room entities, DAOs, and generated database classes
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }

# Keep Bluetooth reflection methods invoked by BluetoothProtocolRegistry
-keepclassmembers class android.bluetooth.BluetoothDevice {
    public int getBatteryLevel();
}
-keepclassmembers class android.bluetooth.BluetoothA2dp {
    public * getCodecStatus(android.bluetooth.BluetoothDevice);
}
-keepclassmembers class android.bluetooth.BluetoothCodecStatus {
    public * getCodecConfig();
}
-keepclassmembers class android.bluetooth.BluetoothCodecConfig {
    public int getCodecType();
    public int getSampleRate();
}

# Keep Manifest-declared services and receivers
-keep class com.example.WaversApplication { *; }
-keep class com.example.audio.BluetoothConnectionReceiver { *; }
-keep class com.example.audio.WaversMediaListenerService { *; }
-keep class com.example.audio.WaversPopupTileService { *; }
-keep class com.example.audio.WaversMediaActionReceiver { *; }

# Keep kotlinx.serialization / JSON annotations if used transitively by Firebase AI Logic
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
