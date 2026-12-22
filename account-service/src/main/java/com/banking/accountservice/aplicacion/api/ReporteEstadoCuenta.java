package com.banking.accountservice.aplicacion.api;

import com.banking.accountservice.dominio.entidades.ClienteLocal;
import com.banking.accountservice.dominio.entidades.RangoFechas;
import java.util.List;

/** Estado de cuenta de un cliente: sus cuentas con saldo y movimientos dentro del rango. */
public record ReporteEstadoCuenta(ClienteLocal cliente, RangoFechas rango, List<CuentaEstado> cuentas) {
}
