package com.example.pizzeriaapp.componentes

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Lógica del Broadcast Receiver: solo se avisa en el paso de «sin Wi-Fi» a «con Wi-Fi».
class DetectorWifiTest {

    @Test
    fun avisaSoloAlPasarDeSinWifiAConWifi() {
        val detector = DetectorWifi()
        detector.registrarEstadoInicial(false)
        assertFalse(detector.seConecto(false))
        assertTrue(detector.seConecto(true))
        // Una misma conexión genera varios broadcasts: los siguientes no repiten el aviso
        assertFalse(detector.seConecto(true))
        assertFalse(detector.seConecto(false))
        assertTrue(detector.seConecto(true))
    }

    @Test
    fun siLaAppPartioConWifiNoAvisaHastaReconectarse() {
        val detector = DetectorWifi()
        detector.registrarEstadoInicial(true)
        assertFalse(detector.seConecto(true))
    }

    @Test
    fun sinEstadoInicialElPrimerWifiSiAvisa() {
        assertTrue(DetectorWifi().seConecto(true))
    }
}
