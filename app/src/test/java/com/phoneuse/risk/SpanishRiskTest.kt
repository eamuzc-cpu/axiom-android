package com.phoneuse.risk

import com.phoneuse.agent.RiskCombine
import com.phoneuse.agent.RiskJudge
import com.phoneuse.i18n.Lang
import com.phoneuse.memory.MemorySecrets
import com.phoneuse.phone.SmsParsers
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/** The phone's safety words in Spanish: what always asks, what may ask, and what must stay quiet. */
class SpanishRiskTest {
    private val harmless = RiskJudge.Judgment(null, null)

    private fun check(category: RiskCategory?, vararg labels: String, pkg: String? = null) =
        labels.forEach { assertEquals(it, category, RiskGuard.classify(it, pkg)) }

    private fun alwaysAsks(category: RiskCategory, vararg labels: String, pkg: String? = null) = labels.forEach {
        assertEquals("$it: the model cannot clear it", category, RiskCombine.combine(RiskGuard.match(it, pkg), harmless))
    }

    @Test fun paymentsAlwaysAskWhateverTheModelSays() = alwaysAsks(
        RiskCategory.MONEY, "Pagar", "PAGAR $4.990", "Transferir", "Transferir a Juan", "Comprar ahora", "Confirmar compra",
        "Finalizar compra", "Hacer pedido", "Enviar dinero", "Realizar transferencia", "$ 12.990", "CLP 12.990",
        "Continuar ¿Confirmas el cargo de $12.990?", "Sí, 5.000 pesos", "Aceptar 5.000 CLP",
    )

    @Test fun chileanBankAppsAskForASendOrACharge() {
        alwaysAsks(RiskCategory.MONEY, "Enviar", "Recargar", "Girar", pkg = "net.veritran.becl.prod")
        assertTrue(RiskGuard.isPayPackage("com.konylabs.ItauMobileBank"))
        assertTrue(RiskGuard.isPayPackage("cl.copec.PagoClick"))
    }

    @Test fun deletingAndLeavingAlwaysAsk() {
        alwaysAsks(RiskCategory.DELETE, "Eliminar", "Borrar chat", "Desinstalar", "Vaciar papelera", "Eliminar definitivamente")
        alwaysAsks(RiskCategory.SECURITY, "Eliminar cuenta", "Cambiar contraseña", "CONTRASEÑA")
        listOf("Eliminar todo", "Borrar todos", "Vaciar papelera", "Restablecer datos de fábrica", "Eliminar mi cuenta", "Seleccionar todo")
            .forEach { assertTrue(it, RiskGuard.irreversible(it)) }
        assertFalse(RiskGuard.irreversible("Eliminar foto"))
    }

    @Test fun sendingAsks() {
        alwaysAsks(RiskCategory.SEND, "Enviar", "Enviar mensaje")
        check(RiskCategory.SEND, "Publicar")
        check(RiskCategory.SEND, "Compartir", pkg = "com.instagram.android")
    }

    @Test fun permissionsAsk() {
        check(RiskCategory.SECURITY, "Permitir", "Desactivar", pkg = "com.android.settings")
        check(RiskCategory.SECURITY, "Permitir acceso a tu cuenta", "Iniciar sesión", "Ingresa tu clave")
        check(null, "No permitir", "Ahora no", "Denegar", pkg = "com.android.settings")
    }

    @Test fun everydayLabelsStayQuiet() = check(
        null, "Apagar", "Página siguiente", "Mis pedidos", "Mis compras", "Formato", "Senderos cercanos", "Sendero", "Mensajes enviados",
        "Transferir archivos", "Transferir la llamada", "Palabras clave", "Borrar búsqueda", "Compartir", "Exportar", "Aceptar",
        "Continuar", "Sí", "Suscribirse", "Recargar página", "Si necesitas ayuda", "Cancelar", "Buscar", "Ajustes", "Activar Wi-Fi",
    )

    @Test fun codesAreHiddenInSpanish() {
        assertEquals("Tu código es ●●●●●●", SmsParsers.maskCodes("Tu código es 123456"))
        assertEquals("CÓDIGO: ●●●●", SmsParsers.maskCodes("CÓDIGO: 1234"))
        assertEquals("Tu código de WhatsApp: ●●●●●●●", SmsParsers.maskCodes("Tu código de WhatsApp: 123-456"))
        assertEquals("Clave dinámica ●●●●●●", SmsParsers.maskCodes("Clave dinámica 654321"))
        assertEquals("Reunión a las 1530", SmsParsers.maskCodes("Reunión a las 1530"))
    }

    @Test fun secretsAreNotRemembered() {
        assertNotNull(MemorySecrets.refusal("Mi contraseña es gato123"))
        assertNotNull(MemorySecrets.refusal("CONTRASEÑA: gato123"))
        assertNotNull(MemorySecrets.refusal("La clave del banco: 4821"))
        assertNull(MemorySecrets.refusal("Usa un gestor de contraseñas"))
    }

    private val korean = Lang.korean
    private val spanish = Lang.spanish

    @After fun restore() {
        Lang.korean = korean
        Lang.spanish = spanish
    }

    @Test fun theAgentAnswersInSpanishOnASpanishPhone() {
        assertTrue(Lang.isSpanish(Locale.forLanguageTag("es-CL")))
        Lang.korean = false
        Lang.spanish = true
        assertEquals("Spanish" to "es", Lang.name to Lang.tag)
    }
}
