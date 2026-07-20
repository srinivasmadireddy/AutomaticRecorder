# Keep Room entities and generated code
-keep class com.autorecorder.app.database.** { *; }
-keep class com.autorecorder.app.model.** { *; }

# Hilt / Dagger generated code is handled by the plugins; no extra rules needed
# for a non-minified debug build. Add app-specific keeps here if you enable R8.
