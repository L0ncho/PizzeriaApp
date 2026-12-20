package cl.duoc.pmy2201.pizzeria.service

import cl.duoc.pmy2201.pizzeria.data.ClienteRepository
import cl.duoc.pmy2201.pizzeria.model.Cliente

/** Busca y registra los clientes del día a través de [clienteRepository], sin aceptar duplicados. */
class ClienteService(private val clienteRepository: ClienteRepository) {

    /**
     * Retorna el cliente registrado igual a uno con [nombre], [correo] y [telefono] (ver [Cliente.equals]),
     * o null si no existe. Si [correo] no es null, [telefono] no influye.
     */
    fun buscar(nombre: String, correo: String?, telefono: String): Cliente? {
        val buscado: Cliente = Cliente(nombre = nombre, telefono = telefono, correo = correo, direccion = "")
        return clienteRepository.clientes.value.find { cliente: Cliente -> cliente == buscado }
    }

    /** Registra [cliente], o retorna false sin agregarlo si ya existía uno igual. */
    fun registrar(cliente: Cliente): Boolean = clienteRepository.agregar(cliente)

    /** Retorna una copia de los clientes del día, en orden de registro. */
    fun clientesDelDia(): Set<Cliente> = clienteRepository.clientes.value.toSet()

    /** Retorna el último cliente registrado, o null si no hay; registrar uno repetido no lo cambia. */
    fun ultimoRegistrado(): Cliente? = clienteRepository.clientes.value.lastOrNull()
}
