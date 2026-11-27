# Reglas R8: nunca usar -keep class * { ... } (anula el shrinking)
# Shizuku.newProcess se llama por reflexión (ShizukuHelper): sin esto R8 lo renombra o lo quita
-keep class rikka.shizuku.Shizuku { *; }
