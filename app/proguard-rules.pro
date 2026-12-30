# Keep Room entities/DAOs and WorkManager workers intact under R8
-keepclassmembers class * extends androidx.room.RoomDatabase {
    void init();
}
-keep class com.daymark.app.data.local.entity.** { *; }
-keep class * extends androidx.work.CoroutineWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
