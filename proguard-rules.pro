# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to flags specified in the
# Android SDK's default ProGuard file.

# Keep ViewBinding generated classes
-keep class com.example.volumebar.databinding.** { *; }

# Keep MVVM ViewModel subclasses (needed for reflection-based instantiation)
-keep class com.example.volumebar.viewmodel.** { *; }

# Keep the BootReceiver and FloatingBarService — referenced by the OS
-keep class com.example.volumebar.receiver.** { *; }
-keep class com.example.volumebar.service.** { *; }
