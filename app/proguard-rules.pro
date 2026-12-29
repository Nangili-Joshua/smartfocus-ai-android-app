# The title classifier's native code looks up these classes by name.
-keep class org.tensorflow.lite.** { *; }
-dontwarn org.tensorflow.lite.**

# Keeps line numbers, so that error reports can be traced back to the source.
-keepattributes SourceFile,LineNumberTable
