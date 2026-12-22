// Datos únicos por ejecución: las bases H2 persisten entre corridas.
function fn() {
  var sufijo = '' + java.lang.System.nanoTime();
  return {
    sufijo: sufijo,
    identificacion: 'K' + sufijo.substring(sufijo.length - 12),
    numeroCuenta: sufijo.substring(sufijo.length - 12),
    clave: '' + java.util.UUID.randomUUID()
  };
}
