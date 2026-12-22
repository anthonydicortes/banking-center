Feature: API de reportes - estado de cuenta (account-service)

  Background:
    * url accountUrl
    * def datos = call read('classpath:karate/datos.js')
    * def hoy = '' + java.time.LocalDate.now()
    * def ayer = '' + java.time.LocalDate.now().minusDays(1)
    * def manana = '' + java.time.LocalDate.now().plusDays(1)
    * def cuenta = { numeroCuenta: '#(datos.numeroCuenta)', tipo: 'Corriente', saldoInicial: 1000, estado: true, clienteId: 1 }
    * def crearCuenta = function(c) { return karate.call('classpath:karate/crear-cuenta.feature', { cuenta: c }).id }
    * def buscar = function(cuentas) { return karate.filter(cuentas, x => x.numeroCuenta == datos.numeroCuenta)[0] }

  Scenario: GET /reportes devuelve cliente, cuentas con saldos y detalle de movimientos del rango
    * def id = crearCuenta(cuenta)
    Given path 'movimientos'
    And header Idempotency-Key = datos.clave
    And request { numeroCuenta: '#(datos.numeroCuenta)', valor: -575 }
    When method post
    Then status 201
    Given path 'reportes'
    And param fecha = ayer + ',' + manana
    And param cliente = 1
    When method get
    Then status 200
    And match response.cliente == { clienteId: 1, nombre: 'Jose Lema', estado: true }
    And match response.fechaInicio == ayer
    And match response.fechaFin == manana
    * def c = buscar(response.cuentas)
    And match c contains { tipo: 'Corriente', estado: true, saldoInicial: 1000, saldoDisponible: 425, totalDepositos: 1000, totalRetiros: -575 }
    And match c.movimientos == '#[2]'
    And match c.movimientos[0] contains { tipo: 'Deposito', valor: 1000, saldo: 1000 }
    And match c.movimientos[1] contains { tipo: 'Retiro', valor: -575, saldo: 425 }
    And match response.cuentas[*].numeroCuenta contains '478758'
    * call read('classpath:karate/eliminar-cuenta.feature') { id: '#(id)' }

  Scenario: GET /reportes con un solo día usa ese día como rango
    * def id = crearCuenta(cuenta)
    Given path 'reportes'
    And param fecha = hoy
    And param cliente = 1
    When method get
    Then status 200
    And match response.fechaInicio == hoy
    And match response.fechaFin == hoy
    And match buscar(response.cuentas).movimientos == '#[1]'
    * call read('classpath:karate/eliminar-cuenta.feature') { id: '#(id)' }

  Scenario: GET /reportes fuera del rango no lista movimientos pero sí el saldo disponible actual
    * def id = crearCuenta(cuenta)
    Given path 'reportes'
    And param fecha = '2000-01-01,2000-01-31'
    And param cliente = 1
    When method get
    Then status 200
    * def c = buscar(response.cuentas)
    And match c.movimientos == []
    And match c contains { saldoDisponible: 1000, totalDepositos: 0, totalRetiros: 0 }
    * call read('classpath:karate/eliminar-cuenta.feature') { id: '#(id)' }

  Scenario: GET /reportes de un cliente sin cuentas devuelve la lista vacía
    Given path 'reportes'
    And param fecha = hoy
    And param cliente = 3
    When method get
    Then status 200
    And match response.cliente.nombre == 'Juan Osorio'
    And match response.cuentas == '#[]'

  Scenario: GET /reportes con un cliente inexistente responde 404
    Given path 'reportes'
    And param fecha = hoy
    And param cliente = 999999
    When method get
    Then status 404
    And match response.error == 'No encontrado'
    And match response.mensaje == 'El cliente con id 999999 no existe'

  Scenario Outline: GET /reportes mal formado responde 400 (<caso>)
    Given path 'reportes'
    And params <parametros>
    When method get
    Then status 400
    And match response.error == 'Solicitud inválida'
    And match response.mensaje == "<mensaje>"

    Examples:
      | caso                | parametros                                      | mensaje                                             |
      | sin fecha           | { cliente: 1 }                                  | Falta el parámetro 'fecha'                          |
      | sin cliente         | { fecha: '2026-01-01' }                         | Falta el parámetro 'cliente'                        |
      | rango invertido     | { fecha: '2026-02-01,2026-01-01', cliente: 1 }  | La fecha inicial no puede ser posterior a la final  |
      | fecha inválida      | { fecha: 'ayer', cliente: 1 }                   | El parámetro 'fecha' tiene un valor inválido        |
      | cliente no numérico | { fecha: '2026-01-01', cliente: 'abc' }         | El parámetro 'cliente' tiene un valor inválido      |
