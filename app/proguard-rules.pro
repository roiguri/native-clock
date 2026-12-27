# Keep Room entities, DAOs, and generated database classes
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep class com.roiguri.burstalarm.data.local.** { *; }

# Keep Kotlin enums used via valueOf / entries in preferences and codecs
-keepclassmembers enum com.roiguri.burstalarm.model.** { *; }
-keepclassmembers enum com.roiguri.burstalarm.ui.theme.** { *; }
-keepclassmembers enum com.roiguri.burstalarm.ui.navigation.** { *; }
