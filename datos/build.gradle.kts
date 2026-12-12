// Módulo de datos: entidades (Cliente, Producto, Pedido), reglas de negocio (costos, descuentos,
// inventario) y el repositorio. Kotlin puro: no depende de Android y se prueba en la JVM.
plugins {
    `java-library`
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
    }
}

dependencies {
    // api: quien usa :datos también ve Resultado y las validaciones de :utilidades
    api(project(":utilidades"))
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.junit)
}
