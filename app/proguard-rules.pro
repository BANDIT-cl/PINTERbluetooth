# Reglas de R8 para el build de release.

# Conserva numeros de linea en los stack traces de Play Console (el mapping.txt los
# traduce a los nombres originales).
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# kotlinx.serialization: las etiquetas se guardan en Room como JSON. La libreria ya trae
# reglas propias, pero estas aseguran que los serializers generados de nuestros modelos
# (y sus companion) no se eliminen ni cambien de forma.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers @kotlinx.serialization.Serializable class com.zplprinter.app.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclasseswithmembers class com.zplprinter.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.zplprinter.app.**$$serializer { *; }
