// Kasiel-Player — raiz do projeto Gradle.
// AGP 9.2.1 tem Kotlin embutido (não é mais necessário aplicar `kotlin-android`).
// O plugin do compilador Compose fixa o KGP em 2.3.21, a mesma versão do compilador.
plugins {
    id("com.android.application") version "9.5.3" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.3.21" apply false
}
