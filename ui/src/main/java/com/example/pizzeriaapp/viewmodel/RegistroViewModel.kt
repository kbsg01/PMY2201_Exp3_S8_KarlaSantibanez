package com.example.pizzeriaapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pizzeriaapp.datos.logica.totalEstimado
import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.repositorio.RepositorioClientes
import com.example.pizzeriaapp.datos.repositorio.RepositorioPedidos
import com.example.pizzeriaapp.datos.repositorio.RepositorioProductos
import com.example.pizzeriaapp.di.AvisosPedidos
import com.example.pizzeriaapp.ui.navegacion.MensajesCarga
import com.example.pizzeriaapp.utilidades.LARGO_MAXIMO_DIRECCION
import com.example.pizzeriaapp.utilidades.LARGO_MAXIMO_NOTAS
import com.example.pizzeriaapp.utilidades.RANGO_CANTIDAD
import com.example.pizzeriaapp.utilidades.Resultado
import com.example.pizzeriaapp.utilidades.errorDeDireccion
import com.example.pizzeriaapp.utilidades.errorDeNotas
import com.example.pizzeriaapp.utilidades.formatearPesos
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

// ViewModel de los formularios de registro: clientes (ClientesActivity) y pedidos
// (FormularioPedidoActivity). Guarda el estado de los formularios, llama al Modelo y prepara
// los datos para la Vista. Las validaciones y cálculos de negocio están en :datos y :utilidades.
class RegistroViewModel(
    private val clientes: RepositorioClientes,
    private val pedidos: RepositorioPedidos,
    productos: RepositorioProductos,
    private val avisos: AvisosPedidos
) : ViewModel() {

    private val menu = productos.obtenerMenu()
    val productosDisponibles: List<String> = menu.map { it.nombre }
    val preciosProductos: Map<String, String> = menu.associate { it.nombre to formatearPesos(it.precio) }

    private val _formularioCliente = MutableLiveData(FormularioClienteUi())
    val formularioCliente: LiveData<FormularioClienteUi> = _formularioCliente

    private val _listaClientes = MutableLiveData<List<FilaClienteUi>>(emptyList())
    val listaClientes: LiveData<List<FilaClienteUi>> = _listaClientes

    private val _borrador = MutableLiveData(BorradorPedido())
    val borrador: LiveData<BorradorPedido> = _borrador

    private val _aviso = MutableLiveData<Aviso?>(null)
    val aviso: LiveData<Aviso?> = _aviso

    // Número del pedido recién registrado: FormularioPedidoActivity lo devuelve como resultado y se cierra
    private val _pedidoRegistrado = MutableLiveData<Int?>(null)
    val pedidoRegistrado: LiveData<Int?> = _pedidoRegistrado

    private val carga = IndicadorCarga()
    val mensajeCarga: LiveData<String?> = carga.mensaje

    // Copia de los clientes del Modelo: se usa para el total estimado y el cliente propuesto
    private var clientesActuales: List<Cliente> = emptyList()
    private var correoElegido: String? = null

    // Los errores de un campo se muestran recién cuando la persona escribió algo en él
    private var direccionTocada = false
    private var notasTocadas = false

    fun cargar(mensaje: String = MensajesCarga.CARGANDO_CLIENTES) {
        viewModelScope.launch { carga.mientras(mensaje) { refrescarClientes() } }
    }

    // --- Formulario de cliente ---
    fun cambiarNombre(valor: String) = actualizarFormulario { copy(nombre = valor.take(60)) }
    fun cambiarTelefono(valor: String) = actualizarFormulario { copy(telefono = valor.take(20)) }
    fun cambiarCorreo(valor: String) = actualizarFormulario { copy(correo = valor.take(80)) }

    fun registrarCliente() {
        val datos = _formularioCliente.value ?: return
        viewModelScope.launch {
            carga.mientras(MensajesCarga.REGISTRANDO_CLIENTE) {
                when (val r = clientes.registrarCliente(datos.nombre, datos.telefono, datos.correo)) {
                    is Resultado.Exito -> {
                        _formularioCliente.value = FormularioClienteUi()
                        _aviso.value = Aviso(listOf("Cliente ${r.valor.nombre} registrado."), esError = false, origen = Origen.CLIENTE)
                        refrescarClientes()
                    }
                    is Resultado.Error -> _aviso.value = Aviso(r.mensajes, esError = true, origen = Origen.CLIENTE)
                }
            }
        }
    }

    // --- Formulario de pedido ---
    fun elegirCliente(correo: String) {
        correoElegido = correo
        publicarBorrador()
    }

    fun cambiarCantidad(producto: String, cantidad: Int) {
        val actual = _borrador.value ?: BorradorPedido()
        publicarBorrador(cantidades = actual.cantidades + (producto to cantidad.coerceIn(0, RANGO_CANTIDAD.last)))
    }

    // Validación en tiempo real: cada letra que se escribe vuelve a validar el campo
    fun cambiarDireccion(valor: String) {
        direccionTocada = true
        publicarBorrador(direccion = valor.take(LARGO_MAXIMO_DIRECCION + 10))
    }

    fun cambiarNotas(valor: String) {
        notasTocadas = true
        publicarBorrador(notas = valor.take(LARGO_MAXIMO_NOTAS + 10))
    }

    fun registrarPedido() {
        val actual = _borrador.value ?: return
        val correo = actual.correoCliente ?: return
        // Al confirmar se muestran todos los errores, aunque el campo no se haya tocado
        direccionTocada = true
        notasTocadas = true
        publicarBorrador()
        if (!(_borrador.value?.puedeConfirmar ?: false)) return

        viewModelScope.launch {
            carga.mientras(MensajesCarga.REGISTRANDO_PEDIDO) {
                when (val r = pedidos.registrarPedido(correo, actual.cantidades, actual.direccion, actual.notas)) {
                    is Resultado.Exito -> {
                        avisos.avisarCambio(r.valor.numero)
                        direccionTocada = false
                        notasTocadas = false
                        _borrador.value = BorradorPedido()
                        publicarBorrador()
                        _aviso.value = Aviso(listOf("Pedido N° ${r.valor.numero} registrado."), esError = false, origen = Origen.PEDIDO)
                        _pedidoRegistrado.value = r.valor.numero
                    }
                    is Resultado.Error -> _aviso.value = Aviso(r.mensajes, esError = true, origen = Origen.PEDIDO)
                }
            }
        }
    }

    fun descartarAviso() {
        _aviso.value = null
    }

    // --- Apoyo ---
    private suspend fun refrescarClientes() {
        val (listaClientes, listaPedidos) = coroutineScope {
            val c = async { clientes.obtenerClientes() }
            val p = async { pedidos.obtenerPedidos() }
            c.await() to p.await()
        }
        clientesActuales = listaClientes
        _listaClientes.value = listaClientes.asReversed().map { cliente ->
            FilaClienteUi(cliente.nombre, cliente.contacto(), cliente.correo, listaPedidos.count { it.cliente == cliente })
        }
        publicarBorrador()
    }

    // Recalcula el borrador completo: cliente propuesto (por defecto el último registrado),
    // total estimado con las reglas de :datos y errores de validación de los campos tocados.
    private fun publicarBorrador(
        cantidades: Map<String, Int> = _borrador.value?.cantidades.orEmpty(),
        direccion: String = _borrador.value?.direccion.orEmpty(),
        notas: String = _borrador.value?.notas.orEmpty()
    ) {
        val cliente = clientesActuales.find { it.correo == correoElegido } ?: clientesActuales.lastOrNull()
        _borrador.value = BorradorPedido(
            correoCliente = cliente?.correo,
            cantidades = cantidades,
            total = formatearPesos(totalEstimado(menu, cantidades, cliente)),
            direccion = direccion,
            notas = notas,
            errorDireccion = errorDeDireccion(direccion).takeIf { direccionTocada },
            errorNotas = errorDeNotas(notas).takeIf { notasTocadas }
        )
        if (_aviso.value?.origen == Origen.PEDIDO && _aviso.value?.esError == true) _aviso.value = null
    }

    private fun actualizarFormulario(cambio: FormularioClienteUi.() -> FormularioClienteUi) {
        _formularioCliente.value = (_formularioCliente.value ?: FormularioClienteUi()).cambio()
        if (_aviso.value?.origen == Origen.CLIENTE && _aviso.value?.esError == true) _aviso.value = null
    }
}
