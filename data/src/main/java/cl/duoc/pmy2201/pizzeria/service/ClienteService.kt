package cl.duoc.pmy2201.pizzeria.service

import cl.duoc.pmy2201.pizzeria.data.ClienteRepository
import cl.duoc.pmy2201.pizzeria.model.Cliente

/**
 * Reglas sobre los clientes registrados en el día. No guarda datos propios: los lee y los agrega
 * a través de [clienteRepository], que no acepta dos clientes iguales (mismo nombre y mismo correo o,
 * si no tienen correo, mismo nombre y mismo teléfono; ver [Cliente.equals]).
 */
class ClienteService(private val clienteRepository: ClienteRepository) {

    /**
     * Retorna el cliente registrado que es igual (==) a uno con [nombre], [correo] y [telefono], o null si no existe.
     * Si [correo] no es null, se compara por nombre y correo y [telefono] no influye;
     * si es null, se compara por nombre y teléfono (ver [Cliente.equals]). La dirección nunca influye.
     */
    fun buscar(nombre: String, correo: String?, telefono: String): Cliente? {
        val buscado: Cliente = Cliente(nombre = nombre, telefono = telefono, correo = correo, direccion = "")
        return clienteRepository.clientes.value.find { cliente: Cliente -> cliente == buscado }
    }

    /**
     * Registra [cliente] en el repositorio. Retorna false si ya existía un cliente igual, en cuyo caso no se agrega.
     */
    fun registrar(cliente: Cliente): Boolean = clienteRepository.agregar(cliente)

    /** Retorna una copia de los clientes registrados en el día, en orden de registro. */
    fun clientesDelDia(): Set<Cliente> = clienteRepository.clientes.value.toSet()

    /**
     * Retorna el último cliente agregado con [registrar], o null si no hay clientes.
     * El repositorio mantiene el orden de registro y no agrega de nuevo un cliente que ya existía,
     * por lo que un cliente repetido no cambia el último.
     */
    fun ultimoRegistrado(): Cliente? = clienteRepository.clientes.value.lastOrNull()
}
