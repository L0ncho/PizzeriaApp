package cl.duoc.pmy2201.pizzeria

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.ClientesViewModel
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.ConsultaViewModel
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.CrearCuentaViewModel
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.LoginViewModel
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.MainViewModel
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.MisPedidosViewModel
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.PedidosViewModel
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.RecuperacionViewModel
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.RegistroViewModel

/*
 * Fábricas de los ViewModels de la app, armadas con las instancias del [ContenedorDependencias].
 * Están en un solo lugar para que las Activities que usan el mismo ViewModel no repitan cómo se crea.
 */

/** Retorna la fábrica de [MainViewModel] con los repositorios y servicios de [contenedor]. */
fun fabricaMainViewModel(contenedor: ContenedorDependencias): ViewModelProvider.Factory = viewModelFactory {
    initializer {
        MainViewModel(
            productoRepository = contenedor.productoRepository,
            inventarioRepository = contenedor.inventarioRepository,
            repartidorRepository = contenedor.repartidorRepository,
            clienteRepository = contenedor.clienteRepository,
            pedidoRepository = contenedor.pedidoRepository,
            registroPedidoService = contenedor.registroPedidoService
        )
    }
}

/** Retorna la fábrica de [RegistroViewModel] con los repositorios y servicios de [contenedor]. */
fun fabricaRegistroViewModel(contenedor: ContenedorDependencias): ViewModelProvider.Factory = viewModelFactory {
    initializer {
        RegistroViewModel(
            productoRepository = contenedor.productoRepository,
            inventarioService = contenedor.inventarioService,
            registroPedidoService = contenedor.registroPedidoService
        )
    }
}

/** Retorna la fábrica de [ConsultaViewModel] con los repositorios y servicios de [contenedor]. */
fun fabricaConsultaViewModel(contenedor: ContenedorDependencias): ViewModelProvider.Factory = viewModelFactory {
    initializer {
        ConsultaViewModel(
            productoRepository = contenedor.productoRepository,
            pedidoRepository = contenedor.pedidoRepository,
            repartidorRepository = contenedor.repartidorRepository,
            inventarioService = contenedor.inventarioService,
            pedidoService = contenedor.pedidoService
        )
    }
}

/** Retorna la fábrica de [ClientesViewModel] con los repositorios y servicios de [contenedor]. */
fun fabricaClientesViewModel(contenedor: ContenedorDependencias): ViewModelProvider.Factory = viewModelFactory {
    initializer {
        ClientesViewModel(
            gestionClientesService = contenedor.gestionClientesService,
            clienteRepository = contenedor.clienteRepository,
            pedidoRepository = contenedor.pedidoRepository
        )
    }
}

/** Retorna la fábrica de [LoginViewModel] con el servicio de autenticación de [contenedor]. */
fun fabricaLoginViewModel(contenedor: ContenedorDependencias): ViewModelProvider.Factory = viewModelFactory {
    initializer {
        LoginViewModel(autenticacionService = contenedor.autenticacionService)
    }
}

/** Retorna la fábrica de [CrearCuentaViewModel] con el servicio de autenticación de [contenedor]. */
fun fabricaCrearCuentaViewModel(contenedor: ContenedorDependencias): ViewModelProvider.Factory = viewModelFactory {
    initializer {
        CrearCuentaViewModel(autenticacionService = contenedor.autenticacionService)
    }
}

/** Retorna la fábrica de [RecuperacionViewModel] con el servicio de autenticación de [contenedor]. */
fun fabricaRecuperacionViewModel(contenedor: ContenedorDependencias): ViewModelProvider.Factory = viewModelFactory {
    initializer {
        RecuperacionViewModel(autenticacionService = contenedor.autenticacionService)
    }
}

/** Retorna la fábrica de [MisPedidosViewModel] con los repositorios y servicios de [contenedor]. */
fun fabricaMisPedidosViewModel(contenedor: ContenedorDependencias): ViewModelProvider.Factory = viewModelFactory {
    initializer {
        MisPedidosViewModel(
            pedidoService = contenedor.pedidoService,
            pedidoRepository = contenedor.pedidoRepository,
            sesionRepository = contenedor.sesionRepository
        )
    }
}

/** Retorna la fábrica de [PedidosViewModel] con los repositorios y servicios de [contenedor]. */
fun fabricaPedidosViewModel(contenedor: ContenedorDependencias): ViewModelProvider.Factory = viewModelFactory {
    initializer {
        PedidosViewModel(
            pedidoRepository = contenedor.pedidoRepository,
            repartidorRepository = contenedor.repartidorRepository,
            pedidoService = contenedor.pedidoService
        )
    }
}
